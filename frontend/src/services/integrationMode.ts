/** Explicit real sessions / opt-in modules. Demo identities never provide real credentials. */
import { realSession } from './realSession'
export type LeaderModule = 'portal' | 'ai' | 'service-center' | 'identity' | 'reservation' | 'academic' | 'operations'
const selected = new Set(String(import.meta.env.VITE_CAMPUS_REAL_MODULES ?? '').split(',').map(value => value.trim()).filter(Boolean))
const pages: Record<LeaderModule, Set<string>> = {
  portal: new Set(['M03','M04','M05','M06','M07','M08','A02','A08','A09','A10']),
  ai: new Set(['M37','A35']),
  'service-center': new Set(['M14','M15','M16','M17','M33','M34','A18','A19','A20','A21','A33','A36']),
  identity: new Set(['M38','M39','M40','A03','A04','A05','A06','A37','A38','A39','A40']),
  reservation: new Set(['M22','M23','M24','M25','M26','M27','M28','A25','A26','A27','A28','A29','A30']),
  operations: new Set(['M18','M19','M20','M21','M29','M30','M31','M32','M35','M36','A22','A23','A24','A31','A32','A34']),
  academic: new Set(['M09','M10','M11','M12','M13','A07','A11','A12','A13','A14','A15','A16','A17']),
}
export function leaderModuleForPage(page: string): LeaderModule | undefined {
  return (Object.keys(pages) as LeaderModule[]).find(module => pages[module].has(page))
}
export function realModuleEnabled(module: LeaderModule): boolean { return selected.has(module) || realSession.value !== null }
export function usesLeaderRealApi(page: string): boolean {
  const module = leaderModuleForPage(page)
  return module !== undefined && realModuleEnabled(module)
}
export function realPageCodes() { return [...new Set(Object.values(pages).flatMap(set => [...set]))] }
