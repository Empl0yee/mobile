import { Body, Controller, Get, Param, ParseIntPipe, Patch, UseGuards } from '@nestjs/common';
import { ApiBearerAuth, ApiOperation, ApiTags } from '@nestjs/swagger';
import type { AdminContext } from '../common/admin-scope.js';
import { CurrentAdmin } from '../common/decorators/current-admin.decorator.js';
import { AdminGuard } from '../common/guards/admin.guard.js';
import { JwtAuthGuard } from '../common/guards/jwt-auth.guard.js';
import { UpdateUserRoleDto } from './dto/update-user-role.dto.js';
import { UpdateUserRoomDto } from './dto/update-user-room.dto.js';
import { UsersService } from './users.service.js';

@ApiTags('Users')
@ApiBearerAuth()
@UseGuards(JwtAuthGuard, AdminGuard)
@Controller('users')
export class UsersController {
  constructor(private readonly usersService: UsersService) {}

  @Get()
  @ApiOperation({ summary: 'List users without password hashes' })
  findAll(@CurrentAdmin() admin: AdminContext) {
    return this.usersService.findAll(admin);
  }

  @Patch(':id/role')
  @ApiOperation({ summary: 'Update a user role (root administrator only)' })
  updateRole(@Param('id', ParseIntPipe) id: number, @Body() dto: UpdateUserRoleDto, @CurrentAdmin() admin: AdminContext) {
    return this.usersService.updateRole(id, dto, admin);
  }

  @Patch(':id/room')
  @ApiOperation({ summary: 'Assign a user to a room' })
  updateRoom(@Param('id', ParseIntPipe) id: number, @Body() dto: UpdateUserRoomDto, @CurrentAdmin() admin: AdminContext) {
    return this.usersService.updateRoom(id, dto.roomId, admin);
  }
}