import { Injectable, NotFoundException } from '@nestjs/common';
import { assertDormitoryAccess, type AdminContext } from '../common/admin-scope.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { CreateLaundryMachineDto } from './dto/create-laundry-machine.dto.js';
import { UpdateLaundryMachineDto } from './dto/update-laundry-machine.dto.js';

@Injectable()
export class LaundryMachinesService {
  constructor(private readonly prisma: PrismaService) {}

  findAll(dormitoryId?: number) {
    return this.prisma.laundryMachine.findMany({
      where: dormitoryId ? { dormitoryId } : undefined,
      orderBy: [{ dormitoryId: 'asc' }, { machineNumber: 'asc' }],
      include: { dormitory: { select: { id: true, name: true, slotDurationHours: true } } },
    });
  }

  async findOne(id: number) {
    const machine = await this.prisma.laundryMachine.findUnique({
      where: { id },
      include: { dormitory: { select: { id: true, name: true, slotDurationHours: true } } },
    });
    if (!machine) {
      throw new NotFoundException('Laundry machine was not found');
    }
    return machine;
  }

  async create(dto: CreateLaundryMachineDto, admin: AdminContext) {
    assertDormitoryAccess(admin, dto.dormitoryId);
    const dormitory = await this.prisma.dormitory.findUnique({ where: { id: dto.dormitoryId } });
    if (!dormitory) {
      throw new NotFoundException('Dormitory was not found');
    }
    return this.prisma.laundryMachine.create({ data: dto });
  }

  async update(id: number, dto: UpdateLaundryMachineDto, admin: AdminContext) {
    const machine = await this.findOne(id);
    assertDormitoryAccess(admin, machine.dormitoryId);
    if (dto.dormitoryId !== undefined) {
      assertDormitoryAccess(admin, dto.dormitoryId);
      const dormitory = await this.prisma.dormitory.findUnique({ where: { id: dto.dormitoryId } });
      if (!dormitory) {
        throw new NotFoundException('Dormitory was not found');
      }
    }
    return this.prisma.laundryMachine.update({ where: { id }, data: dto });
  }

  async updateStatus(id: number, isWorking: boolean, admin: AdminContext) {
    const machine = await this.findOne(id);
    assertDormitoryAccess(admin, machine.dormitoryId);
    return this.prisma.laundryMachine.update({ where: { id }, data: { isWorking } });
  }

  async remove(id: number, admin: AdminContext) {
    const machine = await this.findOne(id);
    assertDormitoryAccess(admin, machine.dormitoryId);
    return this.prisma.laundryMachine.delete({ where: { id } });
  }
}