package simulation.mappers;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
public class SimulationMapper {
    List<DatacenterMapper> datacenters;
    List<VmMapper> vms;
    List<CloudletMapper> cloudlets;
}
