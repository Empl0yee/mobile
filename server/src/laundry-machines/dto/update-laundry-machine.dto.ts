import { PartialType } from '@nestjs/swagger';
import { CreateLaundryMachineDto } from './create-laundry-machine.dto.js';

export class UpdateLaundryMachineDto extends PartialType(CreateLaundryMachineDto) {}
