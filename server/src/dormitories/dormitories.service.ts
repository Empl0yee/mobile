import { BadRequestException, ConflictException, Injectable, NotFoundException } from '@nestjs/common';
import { assertDormitoryAccess, assertRoot, type AdminContext } from '../common/admin-scope.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { CreateDormitoryDto } from './dto/create-dormitory.dto.js';
import { UpdateDormitoryDto } from './dto/update-dormitory.dto.js';

@Injectable()
export class DormitoriesService {
  constructor(private readonly prisma: PrismaService) {}

  findAll() {
    return this.prisma.dormitory.findMany({
      orderBy: { id: 'asc' },
      include: { _count: { select: { rooms: true, laundryMachines: true } } },
    });
  }

  async findOne(id: number) {
    const dormitory = await this.prisma.dormitory.findUnique({
      where: { id },
      include: { _count: { select: { rooms: true, laundryMachines: true } } },
    });
    if (!dormitory) {
      throw new NotFoundException('Dormitory was not found');
    }
    return dormitory;
  }

  create(dto: CreateDormitoryDto, admin: AdminContext) {
    assertRoot(admin);
    this.validateSlotDuration(dto.slotDurationHours);
    return this.prisma.dormitory.create({ data: dto });
  }

  async update(id: number, dto: UpdateDormitoryDto, admin: AdminContext) {
    assertDormitoryAccess(admin, id);
    const existing = await this.findOne(id);
    if (dto.slotDurationHours !== undefined) {
      this.validateSlotDuration(dto.slotDurationHours);
      if (dto.slotDurationHours !== existing.slotDurationHours) {
        const reservedSlotCount = await this.prisma.laundrySlot.count({
          where: {
            machine: { dormitoryId: id },
            startsAt: { gte: new Date() },
            userId: { not: null },
          },
        });
        if (reservedSlotCount > 0) {
          throw new ConflictException('Slot duration cannot change while future bookings exist');
        }
        await this.prisma.laundrySlot.deleteMany({
          where: { machine: { dormitoryId: id }, startsAt: { gte: new Date() } },
        });
      }
    }
    return this.prisma.dormitory.update({ where: { id }, data: dto });
  }

  async remove(id: number, admin: AdminContext) {
    assertRoot(admin);
    await this.findOne(id);
    return this.prisma.dormitory.delete({ where: { id } });
  }

  private validateSlotDuration(hours: number) {
    if (hours < 1 || hours > 24 || 24 % hours !== 0) {
      throw new BadRequestException('slotDurationHours must be a positive divisor of 24');
    }
  }
}