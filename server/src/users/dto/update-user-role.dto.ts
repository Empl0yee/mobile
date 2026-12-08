import { ApiProperty, ApiPropertyOptional } from '@nestjs/swagger';
import { IsEnum, IsInt, IsPositive, ValidateIf } from 'class-validator';
import { UserRole } from '../../generated/prisma/client.js';

export class UpdateUserRoleDto {
  @ApiProperty({ enum: UserRole })
  @IsEnum(UserRole)
  role!: UserRole;

  @ApiPropertyOptional({ example: 1, description: 'Required when role is DORMITORY_ADMIN' })
  @ValidateIf((o: UpdateUserRoleDto) => o.role === UserRole.DORMITORY_ADMIN)
  @IsInt()
  @IsPositive()
  managedDormitoryId?: number;
}