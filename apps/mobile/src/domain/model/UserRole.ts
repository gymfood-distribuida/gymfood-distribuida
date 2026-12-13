export type UserRole = 'CLIENTE' | 'EMPLEADO' | 'JEFE' | 'ADMIN';

export const USER_ROLES: readonly UserRole[] = [
  'CLIENTE',
  'EMPLEADO',
  'JEFE',
  'ADMIN'
] as const;

export function parseUserRole(raw?: string | null): UserRole {
  if (!raw || raw.trim().length === 0) {
    return 'CLIENTE';
  }
  const normalized = raw.trim().toUpperCase();
  if (
    normalized === 'CLIENTE' ||
    normalized === 'EMPLEADO' ||
    normalized === 'JEFE' ||
    normalized === 'ADMIN'
  ) {
    return normalized;
  }
  throw new Error(`Rol no soportado: ${raw}`);
}
