package simulation.mappers;

import lombok.Data;

@Data
public class VmMapper {
    private long size; //image size (MB)
    private int ram; //vm memory (MB)
    private int mips;
    private long bw;
    private int pesNumber; //number of cpus
    private String vmm; //VMM name
    private int instances = 1;
}
