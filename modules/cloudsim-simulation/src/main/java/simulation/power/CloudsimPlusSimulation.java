package simulation.power;

/*
 * CloudSim Plus: A modern, highly-extensible and easier-to-use Framework for
 * Modeling and Simulation of Cloud Computing Infrastructures and Services.
 * http://cloudsimplus.org
 *
 *     Copyright (C) 2015-2021 Universidade da Beira Interior (UBI, Portugal) and
 *     the Instituto Federal de Educação Ciência e Tecnologia do Tocantins (IFTO, Brazil).
 *
 *     This file is part of CloudSim Plus.
 *
 *     CloudSim Plus is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     CloudSim Plus is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with CloudSim Plus. If not, see <http://www.gnu.org/licenses/>.
 */

import com.fasterxml.jackson.databind.ObjectMapper;
import org.cloudsimplus.brokers.DatacenterBroker;
import org.cloudsimplus.brokers.DatacenterBrokerSimple;
import org.cloudsimplus.builders.tables.CloudletsTableBuilder;
import org.cloudsimplus.cloudlets.Cloudlet;
import org.cloudsimplus.cloudlets.CloudletSimple;
import org.cloudsimplus.core.CloudSimPlus;
import org.cloudsimplus.datacenters.Datacenter;
import org.cloudsimplus.datacenters.DatacenterCharacteristics;
import org.cloudsimplus.datacenters.DatacenterCharacteristicsSimple;
import org.cloudsimplus.datacenters.DatacenterSimple;
import org.cloudsimplus.hosts.Host;
import org.cloudsimplus.hosts.HostSimple;
import org.cloudsimplus.listeners.EventInfo;
import org.cloudsimplus.power.models.PowerModel;
import org.cloudsimplus.power.models.PowerModelHostSimple;
import org.cloudsimplus.resources.Pe;
import org.cloudsimplus.resources.PeSimple;
import org.cloudsimplus.schedulers.cloudlet.CloudletSchedulerTimeShared;
import org.cloudsimplus.schedulers.vm.VmSchedulerTimeShared;
import org.cloudsimplus.util.Log;
import org.cloudsimplus.utilizationmodels.UtilizationModelDynamic;
import org.cloudsimplus.utilizationmodels.UtilizationModelFull;
import org.cloudsimplus.vms.HostResourceStats;
import org.cloudsimplus.vms.Vm;
import org.cloudsimplus.vms.VmResourceStats;
import org.cloudsimplus.vms.VmSimple;
import simulation.QueuingDatacenterBroker;
import simulation.mappers.CloudletMapper;
import simulation.mappers.DatacenterMapper;
import simulation.mappers.SimulationMapper;
import simulation.mappers.VmMapper;

import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

import static java.util.Comparator.comparingLong;

/**
 * An example to show power consumption of Hosts and VMs.
 * Realize that for this goal, you define a {@link PowerModel}
 * for each Host by calling {@code host.setPowerModel(powerModel)}.
 *
 * <p>It creates the number of cloudlets defined in
 * {@link #CLOUDLETS}. All cloudlets will require 100% of PEs they are using all the time.
 * Half of these cloudlets are created with the length defined by {@link #CLOUDLET_LENGTH}
 * and the other half will have the double of this length.
 * This way, it's possible to see that for the last half of the
 * simulation time, a Host doesn't use the entire CPU capacity,
 * and therefore doesn't consume the maximum power.</p>
 *
 * <p>However, you may notice in this case that the power usage isn't
 * half of the maximum consumption, because there is a static minimum
 * amount of power to use, even if the Host is idle,
 * which is defined by {@link #STATIC_POWER}.
 * Check {@link PowerModelHostSimple#PowerModelHostSimple(double, double)}.
 * </p>
 *
 * <p>Realize that the Host CPU Utilization History is only stored
 * if VMs utilization history is enabled by calling
 * {@code vm.getUtilizationHistory().enable()}</p>
 *
 * <p>Each line in the table with CPU utilization and power consumption shows
 * the data from the time specified in the line, up to the time before the value in the next line.
 * For instance, consider the scheduling interval is 10, the time in the first line is 1 and
 * it shows 100% CPU utilization and 100 W of power consumption.
 * Then, the next line contains data for time 10.
 * It means that for any point between time 1 to time 10,
 * the CPU utilization and power consumption is the one provided in that first line.</p>
 *
 * @author Manoel Campos da Silva Filho
 * @since CloudSim Plus 1.2.4
 *
 */
public class CloudsimPlusSimulation {
    /**
     * Defines, between other things, the time intervals
     * to keep Hosts CPU utilization history records.
     */
    private static final int SCHEDULING_INTERVAL = 1;
    private static final int HOSTS = 2;
    private static final int HOST_PES = 8;

    /** Indicates the time (in seconds) the Host takes to start up. */
    private static final double HOST_START_UP_DELAY = 5;

    /** Indicates the time (in seconds) the Host takes to shut down. */
    private static final double HOST_SHUT_DOWN_DELAY = 3;

    /** Indicates Host power consumption (in Watts) during startup. */
    private static final double HOST_START_UP_POWER = 5;

    /** Indicates Host power consumption (in Watts) during shutdown. */
    private static final double HOST_SHUT_DOWN_POWER = 3;

    private static final int VMS = 4;
    private static final int VM_PES = 4;

    private static final int CLOUDLETS = 50;
    private static final int CLOUDLET_PES = 2;
    private static final int CLOUDLET_LENGTH = 5000;


    // Cloudsim needs this because it gives an error if the energy is below 1
    private static final int ESP_ENERGY_FAKE_DIFF = 1;

    /**
     * Defines the power a Host uses, even if it's idle (in Watts).
     */
    private static final double STATIC_POWER = 35;

    /**
     * The max power a Host uses (in Watts).
     */
    private static final int MAX_POWER = 50;

    private static CloudSimPlus simulation;
    private  List<Datacenter> datacenterList;
    private  DatacenterBroker broker0;
    private List<Vm> vmList;
    private List<Cloudlet> cloudletList;
    private  List<Host> hostList;

    public static void main(String[] args) {
        new CloudsimPlusSimulation();
    }

    private CloudsimPlusSimulation() {
        /*Enables just some level of log messages.
          Make sure to import org.cloudsimplus.util.Log;*/
        //Log.setLevel(ch.qos.logback.classic.Level.WARN);

        try {
            ObjectMapper mapper = new ObjectMapper();

            // Use the class loader to load the resource
            InputStream inputStream = PowerSimulation.class
                    .getClassLoader()
                    .getResourceAsStream("config.json");

            if (inputStream == null) {
                throw new FileNotFoundException("Resource not found: config.json");
            }

            // Convert to a Map (or a POJO)
            SimulationMapper simulationMapper = mapper.readValue(inputStream, SimulationMapper.class);


            simulation = new CloudSimPlus(0.1);
            simulation.terminateAt(50); // Stops at time 5000 seconds
            hostList = new ArrayList<>(HOSTS);
            datacenterList = createDatacenters(simulationMapper.getDatacenters());
            //Creates a broker that is a software acting on behalf of a cloud customer to manage his/her VMs and Cloudlets
            broker0 = new QueuingDatacenterBroker(simulation);
            broker0.setVmDestructionDelay(50);
            vmList = createVms(simulationMapper.getVms());
            cloudletList = createCloudlets(simulationMapper.getCloudlets());
            broker0.submitVmList(vmList);
            broker0.submitCloudletList(cloudletList);

            String outputFile = "total_power_log.csv";
            double[] cumulativeEnergy = {0.0}; // Joules, store in array to mutate inside lambda

            try (FileWriter writer = new FileWriter(outputFile)) {
                writer.write("time,totalPowerW\n");
                Set<String> timeSet = new HashSet<>();
                // Run every simulation second
                simulation.addOnClockTickListener(evt -> {
                    Double time = simulation.clock();
                    String truncatedTime =String.format("%.1f",time);
                    double totalPowerW = 0.0;

                    // Sum power over all datacenters and hosts
                    for (Datacenter dc : datacenterList) {
                        for (var host : dc.getHostList()) {
                            if(dc.getName().equalsIgnoreCase("EDGE")){
                                totalPowerW += host.getPowerModel().getPower() - ESP_ENERGY_FAKE_DIFF;
                            }
                            else {
                                totalPowerW += host.getPowerModel().getPower();
                            }
                        }
                    }

                    // Energy for this tick (in Joules)
                    double stepEnergyJ = totalPowerW ; // 1s step
                    if(!timeSet.contains(truncatedTime)){
                        cumulativeEnergy[0] += stepEnergyJ;
                        timeSet.add(truncatedTime);
                        try {
                            writer.write(String.format("%.1f,%.4f\n",
                                    time, totalPowerW));
                        } catch (IOException e) {
                            throw new RuntimeException("Error writing to CSV", e);
                        }
                    }

                });

                logPowerPerDatacenter();
                simulation.start();

                System.out.println("------------------------------- SIMULATION FOR SCHEDULING INTERVAL = " + SCHEDULING_INTERVAL + " -------------------------------");
                final var cloudletFinishedList = broker0.getCloudletFinishedList();
                final Comparator<Cloudlet> hostComparator = comparingLong(cl -> cl.getVm().getHost().getId());
                cloudletFinishedList.sort(hostComparator.thenComparing(cl -> cl.getVm().getId()));

                new CloudletsTableBuilder(cloudletFinishedList).build();
                printHostsCpuUtilizationAndPowerConsumption();
                printVmsCpuUtilizationAndPowerConsumption();

            }
            catch (Exception e) {
                System.err.println("Error creating CSV file: " + e.getMessage());
            }

        }
        catch (Exception e) {
            e.printStackTrace();
//            Log.println("The simulation has been terminated due to an unexpected error");
        }
    }

    private void logPowerPerDatacenter() {
        String outputFile = "total_power_per_datacenter_log.csv";

        try  {
            FileWriter writer = new FileWriter(outputFile);
            writer.write("time,datacenter,totalPowerW\n");
            writer.flush();
            Set<String> timeSet = new HashSet<>();
            simulation.addOnClockTickListener(evt -> {
                Double time = evt.getTime();
                String truncatedTime = String.format("%.1f", time);

                for (Datacenter dc : datacenterList) {
                    double totalPowerW = 0.0;
                    for (Host host : dc.getHostList()) {
                        if (dc.getName().equalsIgnoreCase("EDGE")) {
                            totalPowerW += host.getPowerModel().getPower() - ESP_ENERGY_FAKE_DIFF;
                        } else {
                            totalPowerW += host.getPowerModel().getPower();
                        }
                    }
                    String timestamp = truncatedTime + dc.getName();
                    if (!timeSet.contains(timestamp)) {
                        timeSet.add(timestamp);
                        try {
                            writer.write(String.format("%.1f,%s,%.4f\n",
                                    time,
                                    dc.getName(),
                                    totalPowerW
                            ));
                        } catch (IOException e) {
                            throw new RuntimeException("Error writing to CSV", e);
                        }
                    }
                }

            });
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Prints the following information from VM's utilization stats:
     * <ul>
     *   <li>VM's mean CPU utilization relative to the total Host's CPU utilization.
     *       For instance, if the CPU utilization mean of two equal VMs is 100% of their CPU, the utilization
     *       of each one corresponds to 50% of the Host's CPU utilization.</li>
     *   <li>VM's power consumption relative to the total Host's power consumption.</li>
     * </ul>
     *
     * <p>A Host, even if idle, may consume a static amount of power.
     * Lets say it consumes 20 W in idle state and that for each 1% of CPU use it consumes 1 W more.
     * For the 2 VMs of the example above, each one using 50% of CPU will consume 50 W.
     * That is 100 W for the 2 VMs, plus the 20 W that is static.
     * Therefore we have a total Host power consumption of 120 W.
     * </p>
     *
     * <p>
     * If we computer the power consumption for a single VM by
     * calling {@code vm.getHost().getPowerModel().getPower(hostCpuUsage)},
     * we get the 50 W consumed by the VM, plus the 20 W of static power.
     * This adds up to 70 W. If the two VMs are equal and using the same amount of CPU,
     * their power consumption would be the half of the total Host's power consumption.
     * This would be 60 W, not 70.
     * </p>
     *
     * <p>This way, we have to compute VM power consumption by sharing a supposed Host static power
     * consumption with each VM, as it's being shown here.
     * Not all {@link PowerModel} have this static power consumption.
     * However, the way the VM power consumption
     * is computed here, that detail is abstracted.
     * </p>
     */
    private void printVmsCpuUtilizationAndPowerConsumption() {
        vmList.sort(comparingLong(vm -> vm.getHost().getId()));
        for (Vm vm : vmList) {
            final var powerModel = vm.getHost().getPowerModel();
            final double hostStaticPower = powerModel instanceof PowerModelHostSimple powerModelHost ? powerModelHost.getStaticPower() : 0;
            final double hostStaticPowerByVm = hostStaticPower / vm.getHost().getVmCreatedList().size();

            //VM CPU utilization relative to the host capacity
            final double vmRelativeCpuUtilization = vm.getCpuUtilizationStats().getMean() / vm.getHost().getVmCreatedList().size();
            final double vmPower = powerModel.getPower(vmRelativeCpuUtilization) - hostStaticPower + hostStaticPowerByVm; // W
            final VmResourceStats cpuStats = vm.getCpuUtilizationStats();
            System.out.printf(
                    "Vm   %2d CPU Usage Mean: %6.1f%% | Power Consumption Mean: %8.0f W%n",
                    vm.getId(), cpuStats.getMean() *100, vmPower);
        }
    }

    /**
     * The Host CPU Utilization History is only computed
     * if VMs utilization history is enabled by calling
     * {@code vm.getUtilizationHistory().enable()}.
     */
    private void printHostsCpuUtilizationAndPowerConsumption() {
        System.out.println();
        for (final Host host : hostList) {
            printHostCpuUtilizationAndPowerConsumption(host);
        }
        System.out.println();
    }

    private void printHostCpuUtilizationAndPowerConsumption(final Host host) {
        final HostResourceStats cpuStats = host.getCpuUtilizationStats();

        //The total Host's CPU utilization for the time specified by the map key
        final double utilizationPercentMean = cpuStats.getMean();
        final double watts = host.getPowerModel().getPower(utilizationPercentMean);
        System.out.printf(
                "Host %2d CPU Usage mean: %6.1f%% | Power Consumption mean: %8.0f W%n",
                host.getId(), utilizationPercentMean * 100, watts);
    }

    private static List<Datacenter> createDatacenters(List<DatacenterMapper> datacenterMappers){

        final double time_zone = 10.0;         // time zone this resource located
        AtomicInteger nextHostId = new AtomicInteger();
        AtomicInteger nextPeId = new AtomicInteger();
        List<Datacenter> datacenterList = new ArrayList<>();

        for(DatacenterMapper datacenter : datacenterMappers){
            List<Host> hosts = new ArrayList<>();
            final var hostMappers = datacenter.getHosts();
            hostMappers.forEach((hostMapper -> {
                for (int i = 0; i < hostMapper.getInstances(); i++) {
                    List<Pe> peList = new ArrayList<>();


                    hostMapper.getPeList().forEach((Pe -> {
                        for (int j = 0; j < Pe.getInstances(); j++) {
                            peList.add(new PeSimple(Pe.getMips()));
                        }
                    }));

                    final PowerModelHostSimple  powerModel;
                    switch (datacenter.getName()) {
                        case "Edge" -> powerModel = getEspPowerModel();
                        case "Fog" -> powerModel = getRPiPowerModel();
                        case "Cloud" -> powerModel = getVMPowerModel();
                        default -> powerModel = getVMPowerModel();
                    }

                    final var host = new HostSimple(hostMapper.getRam(), hostMapper.getBw(), hostMapper.getStorage(), peList);
                    host.setVmScheduler(new VmSchedulerTimeShared());
                    host.setPowerModel(powerModel);
                    host.setId(nextHostId.getAndIncrement());
                    host.enableUtilizationStats();
//                    host.setStartupDelay(HOST_START_UP_DELAY)
                           host.setShutDownDelay(HOST_SHUT_DOWN_DELAY);
                    hosts.add(host);
                }
            }));

            DatacenterCharacteristics characteristics = new DatacenterCharacteristicsSimple(
                    datacenter.getCost(),datacenter.getCostPerMem(),
                    datacenter.getCostPerStorage(), datacenter.getCostPerBw());
            // 6. Finally, we need to create a PowerDatacenter object.
            try {
                final var dc = new DatacenterSimple(simulation, hosts).setSchedulingInterval(1);
                dc.setName(datacenter.getName());
                datacenterList.add(dc);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }


        return datacenterList;
    }

    private Host createPowerHost(final int id) {
        final var peList = new ArrayList<Pe>(HOST_PES);
        //List of Host's CPUs (Processing Elements, PEs)
        for (int i = 0; i < HOST_PES; i++) {
            peList.add(new PeSimple(1000));
        }

        final long ram = 2048; //in Megabytes
        final long bw = 10000; //in Megabits/s
        final long storage = 1000000; //in Megabytes
        final var vmScheduler = new VmSchedulerTimeShared();

        final var host = new HostSimple(ram, bw, storage, peList);
        host.setStartupDelay(HOST_START_UP_DELAY)
                .setShutDownDelay(HOST_SHUT_DOWN_DELAY);

        final var powerModel = new PowerModelHostSimple(MAX_POWER, STATIC_POWER);
        powerModel
                .setStartupPower(HOST_START_UP_POWER)
                .setShutDownPower(HOST_SHUT_DOWN_POWER);

        host.setId(id)
                .setVmScheduler(vmScheduler)
                .setPowerModel(powerModel);
        host.enableUtilizationStats();

        return host;
    }

    private  List<Vm> createVms( List<VmMapper> vms) {
        //Creates a container to store VMs. This list is passed to the broker later
        List<Vm> list = new ArrayList<>();
        //create VMs
        int nextVmId = 0;
        for (VmMapper vm: vms){
            for (int i = 0; i < vm.getInstances(); i++) {
                VmSimple vmSimple = new VmSimple(nextVmId++, vm.getMips(), vm.getPesNumber());
                vmSimple.setRam(vm.getRam()).setSize(vm.getSize()).enableUtilizationStats();
                vmSimple.setShutDownDelay(10);
                list.add(vmSimple);
            }
        }
        return list;
    }

    private List<Cloudlet> createCloudlets(List<CloudletMapper> cloudlets){
        // Creates a container to store Cloudlets
        List<Cloudlet> list = new ArrayList<>();

        int cloudletListSize = 0;
        for (CloudletMapper cloudlet: cloudlets){
                cloudletListSize += cloudlet.getInstances();
        }
        int nextCloudletId = 0;
        int steps = 20;
        double delayPerStep = 1;

        for (int i = 0; i < steps; i++) {
            for (CloudletMapper cloudlet: cloudlets){
                int stepCloudletListSize =  cloudlet.getInstances() / steps * i;
                for (int j = 0; j < stepCloudletListSize; j++) {
                    final var cloudletSimple = new CloudletSimple(nextCloudletId++, cloudlet.getLength(), cloudlet.getPesNumber())
                            .setFileSize(cloudlet.getFileSize())
                            .setOutputSize(cloudlet.getOutputSize())
//                            .setUtilizationModelCpu(new UtilizationModelFull())
                            .setUtilizationModelCpu(new UtilizationModelDynamic(0.1))
                            .setUtilizationModelRam(new UtilizationModelDynamic(0.2))
                            .setUtilizationModelBw(new UtilizationModelDynamic(0.2));
                    cloudletSimple.setSubmissionDelay(delayPerStep * i);
                    list.add(cloudletSimple);
                }
            }
        }
        return list;
    }
//    /**
//     * Creates a list of Cloudlets.
//     */
//    private List<Cloudlet> createCloudlets() {
//        final var cloudletList = new ArrayList<Cloudlet>(CLOUDLETS);
//        final var utilization = new UtilizationModelDynamic(0.2);
//        for (int i = 0; i < CLOUDLETS; i++) {
//            //Sets half of the cloudlets with the defined length and the other half with the double of it
//            final long length = i < CLOUDLETS / 2 ? CLOUDLET_LENGTH : CLOUDLET_LENGTH * 2;
//            final var cloudlet =
//                    new CloudletSimple(i, length, CLOUDLET_PES)
//                            .setFileSize(1024)
//                            .setOutputSize(1024)
//                            .setUtilizationModelCpu(new UtilizationModelFull())
//                            .setUtilizationModelRam(utilization)
//                            .setUtilizationModelBw(utilization);
//            cloudlet.setSubmissionDelay(i * 5);
//            cloudletList.add(cloudlet);
//        }
//
//        return cloudletList;
//    }
public static PowerModelHostSimple getEspPowerModel() {
//		double maxPowerWatts = 0.53;    // Max power in watts
//		double staticPowerWatts = 0.2;// Idle (baseline) power in watts
    double maxPowerWatts = 0.53 + ESP_ENERGY_FAKE_DIFF;    // Max power in watts
    double staticPowerWatts = 0.2 + ESP_ENERGY_FAKE_DIFF;// Idle (baseline) power in watts
    return new PowerModelHostSimple(maxPowerWatts,staticPowerWatts);
}
    public static PowerModelHostSimple getRPiPowerModel() {
        double maxPowerWatts = 5.1;    // Max power in watts
        double staticPowerWatts = 2.5;// Idle (baseline) power in watts
        return new PowerModelHostSimple(maxPowerWatts,staticPowerWatts);
    }

    public static PowerModelHostSimple getVMPowerModel() {
        double maxPowerWatts = 200;    // Max power in watts
        double staticPowerWatts = 90;// Idle (baseline) power in watts
        return new PowerModelHostSimple(maxPowerWatts,staticPowerWatts);
    }
}