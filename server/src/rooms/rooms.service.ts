import { ConflictException, Injectable, NotFoundException } from '@nestjs/common';
import { assertDormitoryAccess, type AdminContext } from '../common/admin-scope.js';
import { RoomType } from '../generated/prisma/client.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { CreateRoomDto } from './dto/create-room.dto.js';
import { UpdateRoomDto } from './dto/update-room.dto.js';

@Injectable()
export class RoomsService {
  constructor(private readonly prisma: PrismaService) {}

  findAll(dormitoryId?: number) {
    return this.prisma.room.findMany({
      where: dormitoryId ? { dormitoryId } : undefined,
      orderBy: [{ dormitoryId: 'asc' }, { number: 'asc' }],
      include: {
        dormitory: { select: { id: true, name: true } },
        users: { select: { id: true, name: true } },
      },
    });
  }

  async findOne(id: number) {
    const room = await this.prisma.room.findUnique({
      where: { id },
      include: {
        dormitory: { select: { id: true, name: true } },
        users: { select: { id: true, name: true } },
      },
    });
    if (!room) {
      throw new NotFoundException('Room was not found');
    }
    return room;
  }

  async create(dto: CreateRoomDto, admin: AdminContext) {
    assertDormitoryAccess(admin, dto.dormitoryId);
    const dormitory = await this.prisma.dormitory.findUnique({ where: { id: dto.dormitoryId } });
    if (!dormitory) {
      throw new NotFoundException('Dormitory was not found');
    }
    return this.prisma.room.create({ data: { ...dto, type: dto.type } });
  }

  async update(id: number, dto: UpdateRoomDto, admin: AdminContext) {
    const currentRoom = await this.findOne(id);
    assertDormitoryAccess(admin, currentRoom.dormitoryId);
    if (dto.type === RoomType.SINGLE && currentRoom.users.length > 1) {
      throw new ConflictException('A room with two residents cannot be changed to SINGLE');
    }
    if (dto.dormitoryId !== undefined) {
      assertDormitoryAccess(admin, dto.dormitoryId);
      const dormitory = await this.prisma.dormitory.findUnique({ where: { id: dto.dormitoryId } });
      if (!dormitory) {
        throw new NotFoundException('Dormitory was not found');
      }
    }
    return this.prisma.room.update({ where: { id }, data: dto });
  }

  async remove(id: number, admin: AdminContext) {
    const room = await this.findOne(id);
    assertDormitoryAccess(admin, room.dormitoryId);
    return this.prisma.room.delete({ where: { id } });
  }
}