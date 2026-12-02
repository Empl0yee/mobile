import { CanActivate, ExecutionContext, ForbiddenException, Injectable, UnauthorizedException } from '@nestjs/common';
import type { Request } from 'express';
import { UserRole } from '../../generated/prisma/client.js';
import { PrismaService } from '../../prisma/prisma.service.js';
import type { JwtPayload } from './jwt-payload.js';

interface AuthenticatedRequest extends Request {
  user: JwtPayload;
}

@Injectable()
export class AdminGuard implements CanActivate {
  constructor(private readonly prisma: PrismaService) {}

  async canActivate(context: ExecutionContext): Promise<boolean> {
    const request = context.switchToHttp().getRequest<AuthenticatedRequest>();
    const user = await this.prisma.user.findUnique({
      where: { id: request.user.userId },
      select: { email: true, role: true },
    });

    if (!user || user.email !== request.user.email) {
      throw new UnauthorizedException('User no longer exists or token is stale');
    }

    if (user.role !== UserRole.ADMIN) {
      throw new ForbiddenException('Administrator role is required');
    }

    return true;
  }
}
