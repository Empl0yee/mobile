import { ApiProperty } from '@nestjs/swagger';
import { IsInt, Min } from 'class-validator';

export class UpdateUserRoomDto {
  @ApiProperty({ example: 2 })
  @IsInt()
  @Min(1)
  roomId!: number;
}
