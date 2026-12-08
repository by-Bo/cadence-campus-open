import type { Room } from './types'

const teachingBuildings = [
  { id: 'T3', name: '第三教学楼', short: '3 教' },
  { id: 'T4', name: '第四教学楼', short: '4 教' },
]

export function roomBuilding(room: Room) {
  return room.location.split(' · ')[0] ?? room.location
}

export function roomFloor(room: Room) {
  return room.location.match(/(?:^| · )([1-9]\d*)层(?:$| · )/)?.[1] ?? ''
}

export function buildingLabel(building: string) {
  return teachingBuildings.find(entry => entry.name === building)?.short ?? building
}

export function findBuilding(text: string, buildings: string[]) {
  const named = buildings.find(building => text.includes(building))
  if (named) return named
  if (/(?:3\s*教|三教|教三楼)/.test(text) && buildings.includes('第三教学楼')) return '第三教学楼'
  if (/(?:4\s*教|四教|教四楼)/.test(text) && buildings.includes('第四教学楼')) return '第四教学楼'
}

export function matchesRoom(room: Room, building: string, floor: string, number = '') {
  return (!building || roomBuilding(room) === building) && (!floor || roomFloor(room) === floor) &&
    (!number || room.number.includes(number.trim().normalize('NFKC')))
}

export const seedRooms: Room[] = teachingBuildings.flatMap(building =>
  Array.from({ length: 6 }, (_, level) =>
    Array.from({ length: 19 }, (_, index): Room => {
      const floor = level + 1
      const number = String(floor * 100 + index + 1)
      const id = building.id + '-' + number
      const demonstration = id === 'T3-204' || id === 'T3-206'
      return {
        id, number,
        name: demonstration || id === 'T3-201' ? '教三楼 ' + number : building.short + ' ' + number,
        location: building.name + ' · ' + floor + '层',
        capacity: id === 'T3-206' ? 16 : 12,
        equipment: ['投影', '白板'],
        description: demonstration ? undefined : '容量、设备和开放时段为演示配置',
      }
    })
  ).flat()
)

// Keep the established home and booking demo rooms at the front of the catalogue.
const priority = new Map([['T3-204', 0], ['T3-206', 1]])
seedRooms.sort((a, b) => (priority.get(a.id) ?? 2) - (priority.get(b.id) ?? 2))

export function mergeRoomInventory(saved: Room[]) {
  const savedById = new Map(saved.map(room => [room.id, room]))
  const seedIds = new Set(seedRooms.map(room => room.id))
  const additions = saved.filter(room => !seedIds.has(room.id))
  // A manually added room may already represent the same physical door.
  const customDoors = new Set(additions.map(room => roomBuilding(room) + '|' + room.number))
  return [
    ...seedRooms.flatMap(seed => {
      const stored = savedById.get(seed.id)
      if (stored) return [stored]
      return customDoors.has(roomBuilding(seed) + '|' + seed.number) ? [] : [seed]
    }),
    ...additions,
  ]
}
