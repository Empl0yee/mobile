import { Module } from '@nestjs/common';
import { LaundrySlotsController } from './laundry-slots.controller.js';
import { LaundrySlotsService } from './laundry-slots.service.js';

@Module({
  controllers: [LaundrySlotsController],
  providers: [LaundrySlotsService],
})
export class LaundrySlotsModule {}
