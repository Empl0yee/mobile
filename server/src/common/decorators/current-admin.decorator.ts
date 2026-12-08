import { createParamDecorator, ExecutionContext } from '@nestjs/common';
import type { AdminContext } from '../admin-scope.js';

export const CurrentAdmin = createParamDecorator(
  (_: unknown, ctx: ExecutionContext): AdminContext => ctx.switchToHttp().getRequest().admin,
);