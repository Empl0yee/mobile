import { PartialType } from '@nestjs/swagger';
import { CreateDormitoryDto } from './create-dormitory.dto.js';

export class UpdateDormitoryDto extends PartialType(CreateDormitoryDto) {}
