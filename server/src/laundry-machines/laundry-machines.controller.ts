import { Body, Controller, Delete, Get, Param, ParseIntPipe, Patch, Post, Query, UseGuards } from '@nestjs/common';
import { ApiBearerAuth, ApiCreatedResponse, ApiOperation, ApiQuery, ApiTags } from '@nestjs/swagger';
import type { AdminContext } from '../common/admin-scope.js';
import { CurrentAdmin } from '../common/decorators/current-admin.decorator.js';
import { AdminGuard } from '../common/guards/admin.guard.js';
import { JwtAuthGuard } from '../common/guards/jwt-auth.guard.js';
import { DormitoryFilterDto } from '../common/dto/dormitory-filter.dto.js';
import { CreateLaundryMachineDto } from './dto/create-laundry-machine.dto.js';
import { UpdateLaundryMachineDto } from './dto/update-laundry-machine.dto.js';
import { UpdateMachineStatusDto } from './dto/update-machine-status.dto.js';
import { LaundryMachinesService } from './laundry-machines.service.js';

@ApiTags('Laundry Machines')
@Controller('laundry-machines')
export class LaundryMachinesController {
  constructor(private readonly laundryMachinesService: LaundryMachinesService) {}

  @Get()
  @ApiQuery({ name: 'dormitoryId', required: false, type: Number })
  @ApiOperation({ summary: 'List machines, optionally filtered by dormitory' })
  findAll(@Query() query: DormitoryFilterDto) {
    return this.laundryMachinesService.findAll(query.dormitoryId);
  }

  @Get(':id')
  @ApiOperation({ summary: 'Get a laundry machine' })
  findOne(@Param('id', ParseIntPipe) id: number) {
    return this.laundryMachinesService.findOne(id);
  }

  @Post()
  @UseGuards(JwtAuthGuard, AdminGuard)
  @ApiBearerAuth()
  @ApiCreatedResponse({ description: 'Laundry machine created' })
  create(@Body() dto: CreateLaundryMachineDto, @CurrentAdmin() admin: AdminContext) {
    return this.laundryMachinesService.create(dto, admin);
  }

  @Patch(':id')
  @UseGuards(JwtAuthGuard, AdminGuard)
  @ApiBearerAuth()
  update(
    @Param('id', ParseIntPipe) id: number,
    @Body() dto: UpdateLaundryMachineDto,
    @CurrentAdmin() admin: AdminContext,
  ) {
    return this.laundryMachinesService.update(id, dto, admin);
  }

  @Patch(':id/status')
  @UseGuards(JwtAuthGuard, AdminGuard)
  @ApiBearerAuth()
  @ApiOperation({ summary: 'Mark a laundry machine as working or not working' })
  updateStatus(
    @Param('id', ParseIntPipe) id: number,
    @Body() dto: UpdateMachineStatusDto,
    @CurrentAdmin() admin: AdminContext,
  ) {
    return this.laundryMachinesService.updateStatus(id, dto.isWorking, admin);
  }

  @Delete(':id')
  @UseGuards(JwtAuthGuard, AdminGuard)
  @ApiBearerAuth()
  remove(@Param('id', ParseIntPipe) id: number, @CurrentAdmin() admin: AdminContext) {
    return this.laundryMachinesService.remove(id, admin);
  }
}