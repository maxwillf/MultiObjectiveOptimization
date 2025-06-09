package simulation.offloading.policy;

import lombok.Getter;
import lombok.Setter;
import simulation.mappers.CloudletMapper;


@Getter
@Setter
public class CloudletConfiguration extends CloudletMapper {

    private int id;
    // assigned vm id
    private Integer guestId;

    public CloudletConfiguration(CloudletMapper mapper, int id, Integer guestId){
        setFileSize( mapper.getFileSize());
        setLength( mapper.getLength());
        setOutputSize(mapper.getOutputSize());
        setId(id);
        setGuestId(guestId);
    }
}
