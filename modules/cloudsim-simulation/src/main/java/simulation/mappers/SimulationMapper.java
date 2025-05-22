package simulation.mappers;

import lombok.Data;

import java.util.List;

@Data
public class SimulationMapper {
    List<DatabaseMapper> databases;
}
