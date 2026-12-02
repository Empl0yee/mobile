import { BadRequestException, ConflictException, ForbiddenException, Injectable, NotFoundException, UnauthorizedException } from '@nestjs/common';
import { PrismaService } from '../prisma/prisma.service.js';
import type { JwtPayload } from '../common/guards/jwt-payload.js';

@Injectable()
export class LaundrySlotsService {
  constructor(private readonly prisma: PrismaService) {}

  async list(dormitoryId: number, date: string) {
    const startOfDay = new Date(`${date}T00:00:00.000Z`);
    if (Number.isNaN(startOfDay.getTime()) || startOfDay.toISOString().slice(0, 10) !== date) {
      throw new BadRequestException('date must be a valid YYYY-MM-DD date');
    }
    const endOfDay = new Date(startOfDay.getTime() + 24 * 60 * 60 * 1000);
    const dormitory = await this.prisma.dormitory.findUnique({
      where: { id: dormitoryId },
      include: { laundryMachines: { where: { isWorking: true }, select: { id: true } } },
    });
    if (!dormitory) {
      throw new NotFoundException('Dormitory was not found');
    }

    const slotDurationHours = dormitory.slotDurationHours;
    if (slotDurationHours < 1 || slotDurationHours > 24 || 24 % slotDurationHours !== 0) {
      throw new BadRequestException('Dormitory has an invalid slot duration configuration');
    }

    const slotsToCreate = dormitory.laundryMachines.flatMap((machine) =>
      Array.from({ length: 24 / slotDurationHours }, (_, index) => {
        const startsAt = new Date(startOfDay.getTime() + index * slotDurationHours * 60 * 60 * 1000);
        return {
          machineId: machine.id,
          startsAt,
          endsAt: new Date(startsAt.getTime() + slotDurationHours * 60 * 60 * 1000),
        };
      }),
    );

    if (slotsToCreate.length > 0) {
      await this.prisma.laundrySlot.createMany({ data: slotsToCreate, skipDuplicates: true });
    }

    const slots = await this.prisma.laundrySlot.findMany({
      where: {
        machine: { dormitoryId },
        startsAt: { gte: startOfDay, lt: endOfDay },
        OR: [{ machine: { isWorking: true } }, { userId: { not: null } }],
      },
      orderBy: [{ startsAt: 'asc' }, { machineId: 'asc' }],
      select: {
        id: true,
        startsAt: true,
        endsAt: true,
        userId: true,
        machine: { select: { id: true, name: true, machineNumber: true, isWorking: true } },
      },
    });

    return slots.map(({ userId, ...slot }) => ({ ...slot, isBooked: userId !== null }));
  }

  async book(slotId: number, currentUser: JwtPayload) {
    const user = await this.prisma.user.findUnique({
      where: { id: currentUser.userId },
      select: { id: true, email: true, roomId: true, room: { select: { dormitoryId: true } } },
    });
    if (!user || user.email !== currentUser.email) {
      throw new UnauthorizedException('User no longer exists or token is stale');
    }
    if (!user.roomId || !user.room) {
      throw new ForbiddenException('A room assignment is required to book laundry');
    }

    const slot = await this.prisma.laundrySlot.findUnique({
      where: { id: slotId },
      include: { machine: { select: { isWorking: true, dormitoryId: true } } },
    });
    if (!slot) {
      throw new NotFoundException('Laundry slot was not found');
    }
    if (!slot.machine.isWorking) {
      throw new ConflictException('Laundry machine is not working');
    }
    if (slot.machine.dormitoryId !== user.room.dormitoryId) {
      throw new ForbiddenException('You can only book laundry in your assigned dormitory');
    }
    if (slot.startsAt <= new Date()) {
      throw new BadRequestException('A slot in the past cannot be booked');
    }
    if (slot.userId !== null) {
      throw new ConflictException('Laundry slot is already booked');
    }

    const result = await this.prisma.laundrySlot.updateMany({
      where: { id: slot.id, userId: null },
      data: { userId: user.id },
    });
    if (result.count !== 1) {
      throw new ConflictException('Laundry slot was booked by another user');
    }

    return this.prisma.laundrySlot.findUniqueOrThrow({
      where: { id: slot.id },
      select: {
        id: true,
        startsAt: true,
        endsAt: true,
        userId: true,
        machine: { select: { id: true, name: true, machineNumber: true } },
      },
    });
  }

  async cancel(slotId: number, currentUser: JwtPayload) {
    const slot = await this.prisma.laundrySlot.findUnique({ where: { id: slotId } });
    if (!slot) {
      throw new NotFoundException('Laundry slot was not found');
    }
    if (slot.userId !== currentUser.userId) {
      throw new ForbiddenException('You can only cancel your own laundry booking');
    }

    const result = await this.prisma.laundrySlot.updateMany({
      where: { id: slot.id, userId: currentUser.userId },
      data: { userId: null },
    });
    if (result.count !== 1) {
      throw new ConflictException('Laundry booking has already changed');
    }
    return { id: slot.id, userId: null, cancelled: true };
  }
}
