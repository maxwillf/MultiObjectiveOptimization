package simulation.broker;

import org.cloudbus.cloudsim.Cloudlet;
import org.cloudbus.cloudsim.DatacenterBroker;
import org.cloudbus.cloudsim.Vm;
import org.cloudbus.cloudsim.core.CloudActionTags;
import org.cloudbus.cloudsim.core.CloudSim;
import org.cloudbus.cloudsim.core.GuestEntity;
import org.cloudbus.cloudsim.core.SimEvent;

import java.util.ArrayList;
import java.util.List;

public class QueuingDatacenterBroker extends DatacenterBroker {

    private final List<Cloudlet> waitingCloudlets = new ArrayList<>();

    public QueuingDatacenterBroker(String name) throws Exception {
        super(name);
    }

    @Override
    protected void processCloudletReturn(SimEvent ev) {
        super.processCloudletReturn(ev);
        assignWaitingCloudlets();
    }

    @Override
    protected void submitCloudlets() {
        for (Cloudlet cloudlet : getCloudletList()) {
            if (assignCloudletToVm(cloudlet)) {
                getCloudletSubmittedList().add(cloudlet);
            } else {
                waitingCloudlets.add(cloudlet); // Could not assign now, add to waiting
            }
        }
        getCloudletList().clear();
    }

    private boolean assignCloudletToVm(Cloudlet cloudlet) {
        for (GuestEntity vm : vmsCreatedList) {
            if (isVmSuitableForCloudlet(vm,cloudlet)) { // You may need to implement this
                cloudlet.setVmId(vm.getId());
                send(getVmsToDatacentersMap().get(vm.getId()), CloudSim.getMinTimeBetweenEvents(), CloudActionTags.CLOUDLET_SUBMIT, cloudlet);
                return true;
            }
        }
        return false;
    }

    private boolean isVmSuitableForCloudlet(GuestEntity vm, Cloudlet cloudlet){
       double availableMips = vm.getMips() - vm.getCurrentRequestedTotalMips();
       return availableMips >= 0;
    }

    private void assignWaitingCloudlets() {
        List<Cloudlet> toRemove = new ArrayList<>();
        for (Cloudlet cloudlet : waitingCloudlets) {
            if (assignCloudletToVm(cloudlet)) {
                getCloudletSubmittedList().add(cloudlet);
                toRemove.add(cloudlet);
            }
        }
        waitingCloudlets.removeAll(toRemove);
    }
}
