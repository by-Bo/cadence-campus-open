import type { Role } from '../platform'
const groups:Partial<Record<Role,string[]>>={
  student:Array.from({length:40},(_,i)=>'M'+String(i+1).padStart(2,'0')).filter(p=>p!=='M21'),
  teacher:['A16','A17','M26','M27','M28','M29','M30','M31','M32','M33','M34','M03','M04','M05','M06','M07','M08','M09','M10','M12','M13','M14','M15','M16','M18','M19','M20','M35','M36','M37','M38','M39','M40'],
  technician:['M20','M21','M35','M36','M38','M39','M40'],
  counselor:['A02','A08','A09','A18','A19','A36','A40'],
  academic:['A02','A06','A07','A11','A12','A13','A14','A15','A16','A17','A33','A36','A40'],
  logistics:['A02','A06','A20','A21','A22','A23','A24','A33','A36','A40'],
  operator:['A02','A06','A25','A26','A27','A28','A29','A30','A31','A32','A33','A36','A40'],
}
export function defaultAccess(code:string, role:Role){
  if(['M01','M02','A01','M38','M39','M40'].includes(code)) return true
  if(role==='admin') return code.startsWith('A') || ['M35','M36','M38','M39','M40'].includes(code)
  return groups[role]?.includes(code)??false
}
export function landing(role:Role) {return role==='student'?'/':role==='teacher'?'/p/M09':role==='technician'?'/p/M21':'/p/A02'}
