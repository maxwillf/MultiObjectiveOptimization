package simulation.offloading.policy;

import lombok.AllArgsConstructor;
import lombok.Data;
import org.cloudbus.cloudsim.Cloudlet;
import org.cloudbus.cloudsim.core.GuestEntity;
import simulation.mappers.CloudletMapper;

import java.util.List;

@Data
@AllArgsConstructor
public class MappedOffloadingPolicy implements  OffLoadingPolicy {

    private List<CloudletConfiguration> configurations;
    public List<Cloudlet> offloadCloutlets(List<Cloudlet> cloudlets, List<GuestEntity> guestList){

        for(CloudletConfiguration config : configurations) {
            if(config.getGuestId() != null){
                for(Cloudlet cloudlet : cloudlets) {
                    if(config.getId() == cloudlet.getCloudletId()) {
                       cloudlet.setGuestId(config.getGuestId());
                       break;
                    }
                }
            }
        }
        return cloudlets.stream().filter(cloudlet -> cloudlet.getGuestId() >= 0).toList();
    }
}
