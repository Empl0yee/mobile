import { ConflictException, ForbiddenException, Injectable, NotFoundException } from '@nestjs/common';
import { assertDormitoryAccess, assertRoot, isRoot, type AdminContext } from '../common/admin-scope.js';
import { RoomType, UserRole } from '../generated/prisma/client.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { UpdateUserRoleDto } from './dto/update-user-role.dto.js';

@Injectable()
export class UsersService {
  constructor(private readonly prisma: PrismaService) {}

  findAll(admin: AdminContext) {
    const where = isRoot(admin)
      ? {}
      : { OR: [{ room: { dormitoryId: admin.managedDormitoryId! } }, { roomId: null }] };

    return this.prisma.user.findMany({
      where,
      orderBy: { id: 'asc' },
      select: {
        id: true,
        email: true,
        name: true,
        role: true,
        roomId: true,
        managedDormitoryId: true,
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

  async updateRole(id: number, dto: UpdateUserRoleDto, admin: AdminContext) {
    assertRoot(admin);
    if (id === admin.userId && dto.role !== UserRole.ROOT_ADMIN) {
        throw new ForbiddenException(
            'Root administrator cannot remove own root role'
        );
    }
    const user = await this.prisma.user.findUnique({ where: { id }, select: { id: true } });
    if (!user) {
      throw new NotFoundException('User was not found');
    }
    if (dto.role === UserRole.DORMITORY_ADMIN) {
      const dormitory = await this.prisma.dormitory.findUnique({ where: { id: dto.managedDormitoryId! } });
      if (!dormitory) {
        throw new NotFoundException('Dormitory was not found');
      }
    }
    return this.prisma.user.update({
      where: { id },
      data: {
        role: dto.role,
        managedDormitoryId: dto.role === UserRole.DORMITORY_ADMIN ? dto.managedDormitoryId : null,
      },
      select: { id: true, email: true, name: true, role: true, roomId: true, managedDormitoryId: true },
    });
  }

  async updateRoom(id: number, roomId: number, admin: AdminContext) {
    const user = await this.prisma.user.findUnique({
      where: { id },
      select: { id: true, role: true, room: { select: { dormitoryId: true } } },
    });
    if (!user) {
      throw new NotFoundException('User was not found');
    }
    if (!isRoot(admin) && user.role === UserRole.ROOT_ADMIN) {
      throw new ForbiddenException('Only a root administrator can modify a root administrator');
    }
    if (user.room) {
      assertDormitoryAccess(admin, user.room.dormitoryId);
    }

    const room = await this.prisma.room.findUnique({
      where: { id: roomId },
      include: { users: { where: { id: { not: id } }, select: { id: true } } },
    });
    if (!room) {
      throw new NotFoundException('Room was not found');
    }
    assertDormitoryAccess(admin, room.dormitoryId);

    const capacity = room.type === RoomType.SINGLE ? 1 : 2;
    if (room.users.length >= capacity) {
      throw new ConflictException('Room is already at capacity');
    }

    return this.prisma.user.update({
      where: { id },
      data: { roomId },
      select: { id: true, email: true, name: true, role: true, roomId: true, managedDormitoryId: true },
    });
  }
}