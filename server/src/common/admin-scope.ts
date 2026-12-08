import { ForbiddenException } from '@nestjs/common';
import { UserRole } from '../generated/prisma/client.js';

export interface AdminContext {
  userId: number;
  role: typeof UserRole.DORMITORY_ADMIN | typeof UserRole.ROOT_ADMIN;
  managedDormitoryId: number | null;
}

export const isRoot = (admin: AdminContext) => admin.role === UserRole.ROOT_ADMIN;

export function assertRoot(admin: AdminContext) {
  if (!isRoot(admin)) {
    throw new ForbiddenException('Root administrator role is required');
  }
}

export function assertDormitoryAccess(admin: AdminContext, dormitoryId: number) {
  if (isRoot(admin)) return;
  if (admin.managedDormitoryId !== dormitoryId) {
    throw new ForbiddenException('You can only manage your own dormitory');
  }
}