import { Module } from '@nestjs/common';
import { LaundryMachinesController } from './laundry-machines.controller.js';
import { LaundryMachinesService } from './laundry-machines.service.js';

@Module({
  controllers: [LaundryMachinesController],
  providers: [LaundryMachinesService],
})
export class LaundryMachinesModule {}
