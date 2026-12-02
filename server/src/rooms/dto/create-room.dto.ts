import { ApiProperty } from '@nestjs/swagger';
import { IsEnum, IsInt, IsString, Min, MinLength } from 'class-validator';
import { RoomType } from '../../generated/prisma/client.js';

export class CreateRoomDto {
  @ApiProperty({ example: '101' })
  @IsString()
  @MinLength(1)
  number!: string;

  @ApiProperty({ enum: RoomType, example: RoomType.DOUBLE })
  @IsEnum(RoomType)
  type!: RoomType;

  @ApiProperty({ example: 1 })
  @IsInt()
  @Min(1)
  dormitoryId!: number;
}
