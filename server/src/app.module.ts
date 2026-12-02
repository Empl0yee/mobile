import { Module } from '@nestjs/common';
import { ConfigModule } from '@nestjs/config';
import { AuthModule } from './auth/auth.module.js';
import { DormitoriesModule } from './dormitories/dormitories.module.js';
import { LaundryMachinesModule } from './laundry-machines/laundry-machines.module.js';
import { LaundrySlotsModule } from './laundry-slots/laundry-slots.module.js';
import { PrismaModule } from './prisma/prisma.module.js';
import { RoomsModule } from './rooms/rooms.module.js';
import { UsersModule } from './users/users.module.js';

@Module({
  imports: [
    ConfigModule.forRoot({ isGlobal: true }),
    PrismaModule,
    AuthModule,
    DormitoriesModule,
    RoomsModule,
    LaundryMachinesModule,
    LaundrySlotsModule,
    UsersModule,
  ],
})
export class AppModule {}
