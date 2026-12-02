import { Module } from '@nestjs/common';
import { DormitoriesController } from './dormitories.controller.js';
import { DormitoriesService } from './dormitories.service.js';

@Module({
  controllers: [DormitoriesController],
  providers: [DormitoriesService],
})
export class DormitoriesModule {}
