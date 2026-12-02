import { ApiProperty } from '@nestjs/swagger';
import { IsInt, IsString, Min, MinLength } from 'class-validator';

export class CreateDormitoryDto {
  @ApiProperty({ example: 'Dormitory 1' })
  @IsString()
  @MinLength(1)
  name!: string;

  @ApiProperty({ example: 4, description: 'Slot duration in hours; must divide 24 evenly' })
  @IsInt()
  @Min(1)
  slotDurationHours!: number;
}
