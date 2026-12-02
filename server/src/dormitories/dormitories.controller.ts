import { Body, Controller, Delete, Get, Param, ParseIntPipe, Patch, Post, UseGuards } from '@nestjs/common';
import { ApiBearerAuth, ApiCreatedResponse, ApiOkResponse, ApiOperation, ApiTags } from '@nestjs/swagger';
import { AdminGuard } from '../common/guards/admin.guard.js';
import { JwtAuthGuard } from '../common/guards/jwt-auth.guard.js';
import { CreateDormitoryDto } from './dto/create-dormitory.dto.js';
import { UpdateDormitoryDto } from './dto/update-dormitory.dto.js';
import { DormitoriesService } from './dormitories.service.js';

@ApiTags('Dormitories')
@Controller('dormitories')
export class DormitoriesController {
  constructor(private readonly dormitoriesService: DormitoriesService) {}

  @Get()
  @ApiOperation({ summary: 'List dormitories and resource counts' })
  findAll() {
    return this.dormitoriesService.findAll();
  }

  @Get(':id')
  @ApiOperation({ summary: 'Get a dormitory by ID' })
  findOne(@Param('id', ParseIntPipe) id: number) {
    return this.dormitoriesService.findOne(id);
  }

  @Post()
  @UseGuards(JwtAuthGuard, AdminGuard)
  @ApiBearerAuth()
  @ApiCreatedResponse({ description: 'Dormitory created' })
  create(@Body() dto: CreateDormitoryDto) {
    return this.dormitoriesService.create(dto);
  }

  @Patch(':id')
  @UseGuards(JwtAuthGuard, AdminGuard)
  @ApiBearerAuth()
  update(@Param('id', ParseIntPipe) id: number, @Body() dto: UpdateDormitoryDto) {
    return this.dormitoriesService.update(id, dto);
  }

  @Delete(':id')
  @UseGuards(JwtAuthGuard, AdminGuard)
  @ApiBearerAuth()
  @ApiOkResponse({ description: 'Dormitory deleted' })
  remove(@Param('id', ParseIntPipe) id: number) {
    return this.dormitoriesService.remove(id);
  }
}
