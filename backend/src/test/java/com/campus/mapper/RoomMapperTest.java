package com.campus.mapper;

import com.campus.modules.space.mapper.RoomMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class RoomMapperTest {
    @Autowired RoomMapper rooms;

    @Test
    void filtersTheSharedDemoInventory() {
        assertThat(rooms.findRooms(null, null).stream().filter(room -> java.util.Set.of("T3", "T4").contains(room.building()))).hasSize(228);
        var secondFloor = rooms.findRooms("T3", 2);
        assertThat(secondFloor).hasSize(19);
        assertThat(secondFloor).anyMatch(room -> room.id().equals("T3-206") && room.capacity() == 16);
        assertThat(secondFloor).allMatch(room -> room.building().equals("T3") && room.floor() == 2);
    }
}
