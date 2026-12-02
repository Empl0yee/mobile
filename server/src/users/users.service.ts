import { ConflictException, Injectable, NotFoundException } from '@nestjs/common';
import { RoomType, UserRole } from '../generated/prisma/client.js';
import { PrismaService } from '../prisma/prisma.service.js';

@Injectable()
export class UsersService {
  constructor(private readonly prisma: PrismaService) {}

  findAll() {
    return this.prisma.user.findMany({
      orderBy: { id: 'asc' },
      select: {
        id: true,
        email: true,
        name: true,
        role: true,
        roomId: true,
        createdAt: true,
        room: {
          select: {
            id: true,
            number: true,
            type: true,
            dormitory: { select: { id: true, name: true } },
          },
        },
      },
    });
  }

  async updateRole(id: number, role: UserRole) {
    const user = await this.prisma.user.findUnique({ where: { id }, select: { id: true } });
    if (!user) {
      throw new NotFoundException('User was not found');
    }
    return this.prisma.user.update({
      where: { id },
      data: { role },
      select: { id: true, email: true, name: true, role: true, roomId: true },
    });
  }

  async updateRoom(id: number, roomId: number) {
    const user = await this.prisma.user.findUnique({ where: { id }, select: { id: true, roomId: true, role: true } });
    if (!user) {
      throw new NotFoundException('User was not found');
    }

    const room = await this.prisma.room.findUnique({
      where: { id: roomId },
      include: { users: { where: { id: { not: id } }, select: { id: true } } },
    });
    if (!room) {
      throw new NotFoundException('Room was not found');
    }
    const capacity = room.type === RoomType.SINGLE ? 1 : 2;
    if (room.users.length >= capacity) {
      throw new ConflictException('Room is already at capacity');
    }

    return this.prisma.user.update({
      where: { id },
      data: { roomId },
      select: { id: true, email: true, name: true, role: true, roomId: true },
    });
  }
}
