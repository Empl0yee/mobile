import { ApiProperty } from '@nestjs/swagger';
import { IsInt, IsString, Min, MinLength } from 'class-validator';

export class CreateLaundryMachineDto {
  @ApiProperty({ example: 'Washing Machine' })
  @IsString()
  @MinLength(1)
  name!: string;

  @ApiProperty({ example: 'WM-01' })
  @IsString()
  @MinLength(1)
  machineNumber!: string;

  @ApiProperty({ example: 1 })
  @IsInt()
  @Min(1)
  dormitoryId!: number;
}
