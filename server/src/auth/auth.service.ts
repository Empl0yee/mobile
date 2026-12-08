import { ConflictException, Injectable, NotFoundException, UnauthorizedException } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { JwtService } from '@nestjs/jwt';
import { compare, hash } from 'bcryptjs';
import { RoomType, UserRole } from '../generated/prisma/client.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { LoginDto } from './dto/login.dto.js';
import { RegisterDto } from './dto/register.dto.js';

@Injectable()
export class AuthService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly jwtService: JwtService,
    private readonly configService: ConfigService,
  ) {}

  async register(dto: RegisterDto) {
    const email = dto.email.toLowerCase();
    const existingUser = await this.prisma.user.findUnique({ where: { email } });
    if (existingUser) {
      throw new ConflictException('Email is already registered');
    }

    const room = await this.prisma.room.findUnique({
      where: {
        dormitoryId_number: {
          dormitoryId: dto.dormitoryId,
          number: dto.roomNumber.trim(),
        },
      },
      select: { id: true, type: true, users: { select: { id: true } } },
    });
    if (!room) {
      throw new NotFoundException('Room was not found in this dormitory');
    }

    const capacity = room.type === RoomType.SINGLE ? 1 : 2;
    if (room.users.length >= capacity) {
      throw new ConflictException('Room is already at capacity');
    }

    const user = await this.prisma.user.create({
      data: {
        email,
        name: dto.name,
        passwordHash: await hash(dto.password, 12),
        role: UserRole.USER,
        roomId: room.id,
      },
      select: {
        id: true,
        email: true,
        name: true,
        role: true,
        roomId: true,
        managedDormitoryId: true,
        createdAt: true,
      },
    });

    return { user, accessToken: await this.createAccessToken(user.id, user.email) };
  }

  async login(dto: LoginDto) {
    const user = await this.prisma.user.findUnique({ where: { email: dto.email.toLowerCase() } });
    if (!user || !(await compare(dto.password, user.passwordHash))) {
      throw new UnauthorizedException('Invalid email or password');
    }

    return {
      user: {
        id: user.id,
        email: user.email,
        name: user.name,
        role: user.role,
        roomId: user.roomId,
        managedDormitoryId: user.managedDormitoryId,
      },
      accessToken: await this.createAccessToken(user.id, user.email),
    };
  }

  async getProfile(userId: number, email: string) {
    const user = await this.prisma.user.findUnique({
      where: { id: userId },
      select: {
        id: true,
        email: true,
        name: true,
        role: true,
        roomId: true,
        managedDormitoryId: true,
        createdAt: true,
        room: {
          select: {
            id: true,
            number: true,
            type: true,
            dormitory: { select: { id: true, name: true } },
          },
        },
        managedDormitory: { select: { id: true, name: true } },
      },
    });
    if (!user || user.email !== email) {
      throw new UnauthorizedException('User no longer exists or token is stale');
    }
    return user;
  }

  private createAccessToken(userId: number, email: string) {
    return this.jwtService.signAsync(
      { userId, email },
      { expiresIn: this.configService.get<string>('JWT_EXPIRES_IN', '1d') as `${number}${'s' | 'm' | 'h' | 'd'}` },
    );
  }
}