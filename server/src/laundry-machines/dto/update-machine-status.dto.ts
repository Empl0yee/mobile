import { ApiProperty } from '@nestjs/swagger';
import { IsBoolean } from 'class-validator';

export class UpdateMachineStatusDto {
  @ApiProperty({ example: true })
  @IsBoolean()
  isWorking!: boolean;
}
