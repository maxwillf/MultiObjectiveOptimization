package simulation.mappers;

import lombok.Data;

@Data
public class CloudletMapper {
    private long length;
    private long fileSize;
    private long outputSize;
    private int pesNumber;
    private int instances = 1;

}
