package simulation;

import org.cloudsimplus.brokers.DatacenterBrokerSimple;
import org.cloudsimplus.cloudlets.Cloudlet;
import org.cloudsimplus.core.CloudSimPlus;
import org.cloudsimplus.core.events.SimEvent;
import org.cloudsimplus.vms.Vm;
import org.cloudsimplus.vms.VmSimple;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class QueuingDatacenterBroker extends DatacenterBrokerSimple {

    private final List<Cloudlet> waitingCloudlets = new ArrayList<>();

    private final Map<String,Double> vmAvailableMips = new HashMap<>();
    private final Map<String,Double> vmAvailableBw = new HashMap<>();
    private final Map<String,Double> vmAvailableRam = new HashMap<>();

    public QueuingDatacenterBroker(CloudSimPlus simulation) {
        this(simulation, "");
    }

    public QueuingDatacenterBroker(CloudSimPlus simulation, String name) {
        super(simulation, name);
    }


    @Override
    protected Vm defaultVmMapper(Cloudlet cloudlet) {
        if (cloudlet.isBoundToVm()) {
            return cloudlet.getVm();
        } else if (this.getVmExecList().isEmpty()) {
            return Vm.NULL;
        } else {
           List<Vm> vmList =  this.getVmExecList();
           int vmListSize =  vmList.size();
            for (int i = 0; i < vmListSize; i++) {
                final var vm = vmList.get(i);

                if(vmAvailableMips.get(vm.getUid()) == null){

                    vmAvailableMips.put(vm.getUid(),vm.getTotalMipsCapacity());
                    vmAvailableRam.put(vm.getUid(),(double) vm.getRam().getAllocatedResource());
                    vmAvailableBw.put(vm.getUid(), (double) vm.getBw().getAllocatedResource());
                }
               if(isCloudletSuitableForVm(cloudlet,vm)){
                   vmAvailableBw.put(vm.getUid(),vmAvailableBw.get(vm.getUid()) - vm.getBw().getCapacity() * cloudlet.getUtilizationOfBw());
                   vmAvailableRam.put(vm.getUid(),vmAvailableRam.get(vm.getUid()) - vm.getRam().getCapacity() * cloudlet.getUtilizationOfRam());
                   return this.getVmFromCreatedList(i);
               }
            }

            waitingCloudlets.add(cloudlet);
            return Vm.NULL;
        }
    }

    @Override
    public void processEvent(SimEvent evt) {
        int cloudletReturnTag = 15;
        if(evt.getTag() == cloudletReturnTag) {
            Cloudlet cloudlet = (Cloudlet)evt.getData();
            final Vm vm = cloudlet.getVm();

            vmAvailableBw.put(vm.getUid(),vmAvailableBw.get(vm.getUid()) + vm.getBw().getCapacity() * cloudlet.getUtilizationOfBw());
            vmAvailableRam.put(vm.getUid(),vmAvailableRam.get(vm.getUid()) + vm.getRam().getCapacity() * cloudlet.getUtilizationOfRam());

            // TODO: send new custom event for trying to assign waiting cloudlets to vms
            for (Cloudlet waitingCloudlet : waitingCloudlets){
                if(isCloudletSuitableForVm(waitingCloudlet,vm)){
                    submitCloudlet(waitingCloudlet);
                    waitingCloudlets.remove(waitingCloudlet);
                    break;
                }
            }
        }
        super.processEvent(evt);
    }

    private boolean isCloudletSuitableForVm(Cloudlet cloudlet, Vm vm){
        double availableRam = vmAvailableRam.get(vm.getUid());
        double availableBw = vmAvailableBw.get(vm.getUid());

        double requiredRam = cloudlet.getUtilizationModelRam().getUtilization();
        double requiredBw = cloudlet.getUtilizationModelBw().getUtilization();
        return availableRam >= requiredRam && availableBw >=  requiredBw;
    }

//    private boolean assignCloudletToVm(Cloudlet cloudlet) {
//        for (GuestEntity vm : vmsCreatedList) {
//            if (isVmSuitableForCloudlet(vm,cloudlet)) { // You may need to implement this
//                cloudlet.setVmId(vm.getId());
//                send(getVmsToDatacentersMap().get(vm.getId()), CloudSim.getMinTimeBetweenEvents(), CloudAction.CLOUDLET_SUBMIT, cloudlet);
//                return true;
//            }
//        }
//        return false;
//    }

//    private boolean isVmSuitableForCloudlet(GuestEntity vm, Cloudlet cloudlet){
//        double availableMips = vm.getMips() - vm.getCurrentRequestedTotalMips();
//        return availableMips >= 0;
//    }
//
//    private void assignWaitingCloudlets() {
//        List<Cloudlet> toRemove = new ArrayList<>();
//        for (Cloudlet cloudlet : waitingCloudlets) {
//            if (assignCloudletToVm(cloudlet)) {
//                getCloudletSubmittedList().add(cloudlet);
//                toRemove.add(cloudlet);
//            }
//        }
//        waitingCloudlets.removeAll(toRemove);
//    }

    // TODO: override this to select first from smaller datacenter
//    protected Vm defaultVmMapper(Cloudlet cloudlet) {
//        if (cloudlet.isBoundToVm()) {
//            return cloudlet.getVm();
//        } else if (this.getVmExecList().isEmpty()) {
//            return Vm.NULL;
//        } else {
//            this.lastSelectedVmIndex = ++this.lastSelectedVmIndex % this.getVmExecList().size();
//            return this.getVmFromCreatedList(this.lastSelectedVmIndex);
//        }
//    }
}
