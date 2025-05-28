package simulation.offloading.policy;

import org.cloudbus.cloudsim.Cloudlet;
import org.cloudbus.cloudsim.core.GuestEntity;

import java.util.List;

public interface OffLoadingPolicy {
    public List<Cloudlet> offloadCloutlets(List<Cloudlet> cloudlets, List<GuestEntity> guestList);

}
