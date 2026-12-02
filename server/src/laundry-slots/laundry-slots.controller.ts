import { Controller, Delete, Get, Param, ParseIntPipe, Post, Query, UseGuards } from '@nestjs/common';
import { ApiBearerAuth, ApiOperation, ApiTags } from '@nestjs/swagger';
import { CurrentUser } from '../common/decorators/current-user.decorator.js';
import { JwtAuthGuard } from '../common/guards/jwt-auth.guard.js';
import type { JwtPayload } from '../common/guards/jwt-payload.js';
import { ListLaundrySlotsDto } from './dto/list-laundry-slots.dto.js';
import { LaundrySlotsService } from './laundry-slots.service.js';

@ApiTags('Laundry Slots')
@Controller('laundry-slots')
export class LaundrySlotsController {
  constructor(private readonly laundrySlotsService: LaundrySlotsService) {}

  @Get()
  @ApiOperation({ summary: 'List or generate daily slots for working machines in a dormitory' })
  list(@Query() query: ListLaundrySlotsDto) {
    return this.laundrySlotsService.list(query.dormitoryId, query.date);
  }

  @Post(':id/book')
  @UseGuards(JwtAuthGuard)
  @ApiBearerAuth()
  @ApiOperation({ summary: 'Book an available laundry slot' })
  book(@Param('id', ParseIntPipe) id: number, @CurrentUser() user: JwtPayload) {
    return this.laundrySlotsService.book(id, user);
  }

  @Delete(':id/booking')
  @UseGuards(JwtAuthGuard)
  @ApiBearerAuth()
  @ApiOperation({ summary: 'Cancel your own laundry booking' })
  cancel(@Param('id', ParseIntPipe) id: number, @CurrentUser() user: JwtPayload) {
    return this.laundrySlotsService.cancel(id, user);
  }
}
