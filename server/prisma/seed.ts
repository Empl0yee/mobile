import 'dotenv/config';
import { PrismaPg } from '@prisma/adapter-pg';
import { hash } from 'bcryptjs';
import { PrismaClient, RoomType, UserRole } from '../src/generated/prisma/client.js';

const adapter = new PrismaPg({
  connectionString: process.env.DATABASE_URL ?? 'postgresql://postgres:postgres@localhost:5432/laundry_booking?schema=public',
});
const prisma = new PrismaClient({ adapter });

async function main() {
  const slotDurations = [4, 3, 6, 4, 8, 3, 12, 4, 6];
  const machineCounts = [1, 2, 3, 4, 5, 6, 7, 8, 9];

  for (let index = 0; index < 9; index += 1) {
    const dormitory = await prisma.dormitory.upsert({
      where: { name: `Dormitory ${index + 1}` },
      update: { slotDurationHours: slotDurations[index] },
      create: { name: `Dormitory ${index + 1}`, slotDurationHours: slotDurations[index] },
    });

    for (let machineIndex = 1; machineIndex <= machineCounts[index]; machineIndex += 1) {
      await prisma.laundryMachine.upsert({
        where: {
          dormitoryId_machineNumber: {
            dormitoryId: dormitory.id,
            machineNumber: `WM-${String(machineIndex).padStart(2, '0')}`,
          },
        },
        update: { name: `Washing Machine ${machineIndex}`, isWorking: true },
        create: {
          name: `Washing Machine ${machineIndex}`,
          machineNumber: `WM-${String(machineIndex).padStart(2, '0')}`,
          isWorking: true,
          dormitoryId: dormitory.id,
        },
      });
    }

    for (let roomIndex = 1; roomIndex <= 8; roomIndex += 1) {
      await prisma.room.upsert({
        where: {
          dormitoryId_number: {
            dormitoryId: dormitory.id,
            number: `${index + 1}${String(roomIndex).padStart(2, '0')}`,
          },
        },
        update: { type: roomIndex % 3 === 0 ? RoomType.SINGLE : RoomType.DOUBLE },
        create: {
          number: `${index + 1}${String(roomIndex).padStart(2, '0')}`,
          type: roomIndex % 3 === 0 ? RoomType.SINGLE : RoomType.DOUBLE,
          dormitoryId: dormitory.id,
        },
      });
    }
  }

  const adminEmail = (process.env.ADMIN_EMAIL ?? 'admin@example.com').toLowerCase();
  const adminPassword = process.env.ADMIN_PASSWORD ?? 'ChangeMe123!';
  const existingAdmin = await prisma.user.findUnique({ where: { email: adminEmail } });

  if (!existingAdmin) {
    await prisma.user.create({
      data: {
        email: adminEmail,
        name: 'System Administrator',
        passwordHash: await hash(adminPassword, 12),
        role: UserRole.ADMIN,
      },
    });
  }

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
