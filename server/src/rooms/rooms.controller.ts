import { Body, Controller, Delete, Get, Param, ParseIntPipe, Patch, Post, Query, UseGuards } from '@nestjs/common';
import { ApiBearerAuth, ApiCreatedResponse, ApiOperation, ApiQuery, ApiTags } from '@nestjs/swagger';
import type { AdminContext } from '../common/admin-scope.js';
import { CurrentAdmin } from '../common/decorators/current-admin.decorator.js';
import { AdminGuard } from '../common/guards/admin.guard.js';
import { JwtAuthGuard } from '../common/guards/jwt-auth.guard.js';
import { DormitoryFilterDto } from '../common/dto/dormitory-filter.dto.js';
import { CreateRoomDto } from './dto/create-room.dto.js';
import { UpdateRoomDto } from './dto/update-room.dto.js';
import { RoomsService } from './rooms.service.js';

@ApiTags('Rooms')
@Controller('rooms')
export class RoomsController {
  constructor(private readonly roomsService: RoomsService) {}

  @Get()
  @ApiQuery({ name: 'dormitoryId', required: false, type: Number })
  @ApiOperation({ summary: 'List rooms, optionally filtered by dormitory' })
  findAll(@Query() query: DormitoryFilterDto) {
    return this.roomsService.findAll(query.dormitoryId);
  }

  @Get(':id')
  @ApiOperation({ summary: 'Get a room and its residents' })
  findOne(@Param('id', ParseIntPipe) id: number) {
    return this.roomsService.findOne(id);
  }

  @Post()
  @UseGuards(JwtAuthGuard, AdminGuard)
  @ApiBearerAuth()
  @ApiCreatedResponse({ description: 'Room created' })
  create(@Body() dto: CreateRoomDto, @CurrentAdmin() admin: AdminContext) {
    return this.roomsService.create(dto, admin);
  }

  @Patch(':id')
  @UseGuards(JwtAuthGuard, AdminGuard)
  @ApiBearerAuth()
  update(@Param('id', ParseIntPipe) id: number, @Body() dto: UpdateRoomDto, @CurrentAdmin() admin: AdminContext) {
    return this.roomsService.update(id, dto, admin);
  }

  @Delete(':id')
  @UseGuards(JwtAuthGuard, AdminGuard)
  @ApiBearerAuth()
  remove(@Param('id', ParseIntPipe) id: number, @CurrentAdmin() admin: AdminContext) {
    return this.roomsService.remove(id, admin);
  }
}