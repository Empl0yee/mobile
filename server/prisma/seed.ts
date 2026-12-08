import 'dotenv/config';
import { PrismaPg } from '@prisma/adapter-pg';
import { hash } from 'bcryptjs';
import { PrismaClient, RoomType, UserRole } from '../src/generated/prisma/client.js';

const adapter = new PrismaPg({
  connectionString: process.env.DATABASE_URL ?? 'postgresql://postgres:postgres@localhost:5432/laundry_booking?schema=public',
});
const prisma = new PrismaClient({ adapter });

const romanNumerals = ['I', 'II', 'III', 'IV', 'V', 'VI', 'VII', 'VIII', 'IX'];
const slotDurations = [3, 4, 4, 4, 3, 2, 4, 4, 4];
const machineCounts = [3, 3, 4, 8, 8, 6, 10, 10, 9];
const floorCounts = [8, 4, 4, 6, 9, 6, 15, 10, 10];
const ROOMS_PER_FLOOR = 24;

async function main() {
  for (let index = 0; index < romanNumerals.length; index += 1) {
    const dormNumber = index + 1;
    const name = `${romanNumerals[index]} DS`;

    const dormitory = await prisma.dormitory.upsert({
      where: { name },
      update: { slotDurationHours: slotDurations[index] },
      create: { name, slotDurationHours: slotDurations[index] },
    });

    // Washing machines
    for (let machineIndex = 1; machineIndex <= machineCounts[index]; machineIndex += 1) {
      const machineNumber = `WM-${String(machineIndex).padStart(2, '0')}`;
      await prisma.laundryMachine.upsert({
        where: { dormitoryId_machineNumber: { dormitoryId: dormitory.id, machineNumber } },
        update: { name: `Washing Machine ${machineIndex}`, isWorking: true },
        create: {
          name: `Washing Machine ${machineIndex}`,
          machineNumber,
          isWorking: true,
          dormitoryId: dormitory.id,
        },
      });
    }

    // Rooms: "1" (single) + n01..n24 for every floor n
    const rooms: { number: string; type: RoomType; dormitoryId: number }[] = [
      { number: '1', type: RoomType.SINGLE, dormitoryId: dormitory.id },
    ];
    for (let floor = 1; floor <= floorCounts[index]; floor += 1) {
      for (let roomIndex = 1; roomIndex <= ROOMS_PER_FLOOR; roomIndex += 1) {
        rooms.push({
          number: `${floor}${String(roomIndex).padStart(2, '0')}`,
          type: RoomType.DOUBLE,
          dormitoryId: dormitory.id,
        });
      }
    }
    await prisma.room.createMany({ data: rooms, skipDuplicates: true });

    // Dormitory admin: adminN@example.com / adminNadminN
    const email = `admin${dormNumber}@example.com`;
    const passwordHash = await hash(`admin${dormNumber}admin${dormNumber}`, 12);
    await prisma.user.upsert({
      where: { email },
      update: { passwordHash, role: UserRole.DORMITORY_ADMIN, managedDormitoryId: dormitory.id },
      create: {
        email,
        name: `Administrator ${name}`,
        passwordHash,
        role: UserRole.DORMITORY_ADMIN,
        managedDormitoryId: dormitory.id,
      },
    });
  }
      // Root admin
  const rootEmail = (process.env.ROOT_ADMIN_EMAIL ?? 'root@example.com').toLowerCase();
  const rootPassword = process.env.ROOT_ADMIN_PASSWORD ?? 'rootroot';
  const rootPasswordHash = await hash(rootPassword, 12);
  await prisma.user.upsert({
    where: { email: rootEmail },
    update: { passwordHash: rootPasswordHash, role: UserRole.ROOT_ADMIN, managedDormitoryId: null },
    create: {
      email: rootEmail,
      name: 'Root Administrator',
      passwordHash: rootPasswordHash,
      role: UserRole.ROOT_ADMIN,
      managedDormitoryId: null,
    },
  });

  console.info('Database seed completed');
}

main()
  .catch((error: unknown) => {
    console.error(error);
    process.exitCode = 1;
  })
  .finally(async () => {
    await prisma.$disconnect();
  });