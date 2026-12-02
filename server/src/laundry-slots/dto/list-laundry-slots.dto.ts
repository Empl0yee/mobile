import { ApiProperty } from '@nestjs/swagger';
import { Type } from 'class-transformer';
import { IsInt, Matches, Min } from 'class-validator';

export class ListLaundrySlotsDto {
  @ApiProperty({ example: 1 })
  @Type(() => Number)
  @IsInt()
  @Min(1)
  dormitoryId!: number;

  @ApiProperty({ example: '2026-10-20', description: 'Calendar date interpreted in UTC' })
  @Matches(/^\d{4}-\d{2}-\d{2}$/)
  date!: string;
}
