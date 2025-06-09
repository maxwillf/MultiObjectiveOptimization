package simulation.offloading;

import org.cloudbus.cloudsim.Cloudlet;
import org.cloudbus.cloudsim.DatacenterBroker;
import org.cloudbus.cloudsim.Log;
import org.cloudbus.cloudsim.core.CloudActionTags;
import org.cloudbus.cloudsim.core.CloudSim;
import org.cloudbus.cloudsim.core.GuestEntity;
import org.cloudbus.cloudsim.lists.VmList;
import simulation.offloading.policy.OffLoadingPolicy;

import java.util.ArrayList;
import java.util.List;

public class PolicyDatacenterBroker extends DatacenterBroker {

    private final OffLoadingPolicy offLoadingPolicy;
    public PolicyDatacenterBroker(String name,OffLoadingPolicy policy) throws Exception {
        super(name);
        offLoadingPolicy = policy;
    }

    @Override
    protected void submitCloudlets() {
        List<Cloudlet> successfullySubmitted = new ArrayList<>();
        final List<Cloudlet> assignedCloudlets = offLoadingPolicy.offloadCloutlets(getCloudletList(),getGuestsCreatedList());
        for (Cloudlet cloudlet : assignedCloudlets) {
            // still need check if cloudlets for partial solutions are being set to some default value
            // maybe simply don`t seed the cloudlets to the simulation if they aren`t assigned to anything
            final var vmsToDat = getVmsToDatacentersMap();
            sendNow(vmsToDat.get(cloudlet.getGuestId()), CloudActionTags.CLOUDLET_SUBMIT, cloudlet);
            cloudletsSubmitted++;
            getCloudletSubmittedList().add(cloudlet);
            successfullySubmitted.add(cloudlet);
        }

        // remove submitted cloudlets from waiting list
        getCloudletList().removeAll(successfullySubmitted);
    }
}
