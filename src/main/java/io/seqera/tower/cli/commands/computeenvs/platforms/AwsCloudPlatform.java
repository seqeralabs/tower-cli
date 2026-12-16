/*
 * Copyright 2021-2026, Seqera.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.seqera.tower.cli.commands.computeenvs.platforms;

import io.seqera.tower.ApiException;
import io.seqera.tower.cli.exceptions.TowerRuntimeException;
import io.seqera.tower.model.AwsCloudConfig;
import io.seqera.tower.model.ComputeEnvComputeConfig.PlatformEnum;
import io.seqera.tower.model.SchedConfig;
import io.seqera.tower.model.SchedConfigAdditionalRegion;
import io.seqera.tower.model.SchedConfigNetwork;
import picocli.CommandLine.ArgGroup;
import picocli.CommandLine.ITypeConverter;
import picocli.CommandLine.Option;
import picocli.CommandLine.TypeConversionException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AwsCloudPlatform extends AbstractPlatform<AwsCloudConfig> {

    @Option(names = {"--work-dir"}, description = "Nextflow work directory. Path where workflow intermediate files are stored. Must be an S3 bucket path (e.g., s3://your-bucket/work). Credentials must have read-write access.", required = true)
    public String workDir;

    @Option(names = {"-r", "--region"}, description = "AWS region where EC2 instances will be launched (e.g., us-east-1, eu-west-1).", required = true)
    public String region;

    @Option(names = {"--allow-buckets"}, description = "S3 buckets that the compute environment can access. Comma-separated list of S3 bucket names or paths to grant read-write permissions for workflow data.", split = ",")
    public List<String> allowBuckets;

    @ArgGroup(heading = "%nScheduler options:%n", validate = false)
    public SchedOptions sched;

    @ArgGroup(heading = "%nAdvanced options:%n", validate = false)
    public AdvancedOptions adv;

    public AwsCloudPlatform() {
        super(PlatformEnum.AWS_CLOUD);
    }

    @Option(names = {"--fusion-metrics-collection"}, negatable = true, description = "Send Fusion metrics to Seqera for this compute environment. Fusion always generates the metrics; this only controls whether they are collected and sent to Seqera. Only valid when Fusion is enabled. If unset, Platform applies its default.")
    public Boolean fusionMetricsCollection;

    @Override
    public Boolean fusionMetricsCollectionEnabled() {
        return fusionMetricsCollection;
    }

    @Override
    public AwsCloudConfig computeConfig() throws ApiException, IOException {
        AwsCloudConfig config = new AwsCloudConfig();

        config
                .waveEnabled(true)
                .fusion2Enabled(true)
                .schedEnabled(sched != null && Boolean.TRUE.equals(sched.schedEnabled))

                // Main
                .region(region)
                .allowBuckets(allowBuckets);

        if (sched != null) {
            SchedConfig schedConfig = new SchedConfig();
            if (sched.provisioningModel != null) {
                schedConfig.provisioningModel(sched.provisioningModel);
            }
            if (sched.machineTypes != null) {
                schedConfig.machineTypes(sched.machineTypes);
            }
            // additionalRegions is JsonNullable: setting null would send an explicit null.
            if (sched.additionalRegions != null) {
                schedConfig.additionalRegions(sched.additionalRegions);
            }
            config.schedConfig(schedConfig);
        }

        // Advanced
        if (adv != null) {
            if (adv.ebsKmsKeyId != null && !Boolean.TRUE.equals(adv.ebsEncrypted)) {
                throw new TowerRuntimeException("EBS KMS key requires EBS encryption to be enabled (--ebs-encryption).");
            }

            if (adv.subnetId != null && adv.subnetIds != null) {
                throw new TowerRuntimeException("Options --subnet-id and --subnet-ids are mutually exclusive; use --subnet-ids.");
            }

            config
                    .instanceType(adv.instanceType)
                    .imageId(adv.imageId)
                    .arm64Enabled(adv.arm64Enabled)
                    .ec2KeyPair(adv.ec2KeyPair)
                    .ebsBootSize(adv.ebsBootSize)
                    .ebsEncrypted(adv.ebsEncrypted)
                    .ebsKmsKeyId(adv.ebsKmsKeyId)
                    .instanceProfileArn(adv.instanceProfileArn)
                    .vpcId(adv.vpcId)
                    .subnetId(adv.subnetId)
                    .subnetIds(adv.subnetIds)
                    .securityGroups(adv.securityGroups)
                    .logGroup(adv.logGroup);

            // secretsKmsKeyId is JsonNullable: setting null would send an explicit null.
            if (adv.secretsKmsKeyId != null) {
                config.secretsKmsKeyId(adv.secretsKmsKeyId);
            }
        }

        // Common
        config.workDir(workDir)
                .preRunScript(preRunScriptString())
                .postRunScript(postRunScriptString())
                .nextflowConfig(nextflowConfigString())
                .environment(environmentVariables());

        return config;
    }

    public static class SchedOptions {
        @Option(names = {"--sched-enabled"}, description = "Enable the Seqera scheduler for this compute environment. Defaults to false if not specified.")
        public Boolean schedEnabled;

        @Option(names = {"--provisioning-model"}, description = "Instance provisioning model used by the Seqera scheduler. Valid values: SPOT, SPOT_FIRST, ONDEMAND.")
        public SchedConfig.ProvisioningModelEnum provisioningModel;

        @Option(names = {"--sched-machine-types"}, description = "EC2 instance types for compute nodes managed by the Seqera scheduler. Comma-separated list (e.g., m5.xlarge,c5.2xlarge). Leave empty to let the scheduler select the most cost-effective types.", split = ",")
        public List<String> machineTypes;

        @Option(names = {"--sched-additional-region"}, paramLabel = "<region>[,<key>=<value>...]", converter = AdditionalRegionConverter.class, description = "Region besides the compute environment region where the Seqera scheduler may run tasks. Repeat the option for each region. The region must be on the same continent as the compute environment region. Optionally follow it with the network its instances use there: vpc-id, subnet-ids (from a single VPC) and security-groups, e.g. eu-west-2,subnet-ids=subnet-a,subnet-b,security-groups=sg-1. Without a network the default VPC of the region is used; without security groups the scheduler creates an egress-only one.")
        public List<SchedConfigAdditionalRegion> additionalRegions;
    }

    /**
     * Parses one {@code --sched-additional-region} value: comma-separated tokens where the first may be the bare
     * region and every other token is {@code key=value}. A token without {@code =} after a list key
     * ({@code subnet-ids}, {@code security-groups}) adds another item to that list, so lists read like the other
     * comma-separated options of the command.
     */
    public static class AdditionalRegionConverter implements ITypeConverter<SchedConfigAdditionalRegion> {

        static final String REGION = "region";
        static final String VPC_ID = "vpc-id";
        static final String SUBNET_IDS = "subnet-ids";
        static final String SECURITY_GROUPS = "security-groups";

        @Override
        public SchedConfigAdditionalRegion convert(String value) {
            String region = null;
            String vpcId = null;
            List<String> subnetIds = null;
            List<String> securityGroups = null;
            Set<String> seen = new HashSet<>();
            String listKey = null;

            String[] tokens = value.split(",", -1);
            for (int i = 0; i < tokens.length; i++) {
                String token = tokens[i].trim();
                int eq = token.indexOf('=');
                String key;
                String item;
                if (eq < 0) {
                    if (token.isEmpty()) {
                        throw invalid(value, "it has an empty item");
                    }
                    if (i == 0) {
                        key = REGION;
                    } else if (listKey != null) {
                        key = listKey;
                    } else {
                        throw invalid(value, "'" + token + "' is not a key=value pair");
                    }
                    item = token;
                } else {
                    key = token.substring(0, eq).trim();
                    item = token.substring(eq + 1).trim();
                    if (item.isEmpty()) {
                        throw invalid(value, "'" + key + "' has no value");
                    }
                    if (!seen.add(key)) {
                        throw invalid(value, "'" + key + "' is given more than once");
                    }
                }

                listKey = null;
                switch (key) {
                    case REGION:
                        // A bare first token is the region too, so a later region=... counts as a repeat.
                        seen.add(REGION);
                        region = item;
                        break;
                    case VPC_ID:
                        vpcId = item;
                        break;
                    case SUBNET_IDS:
                        if (subnetIds == null) subnetIds = new ArrayList<>();
                        subnetIds.add(item);
                        listKey = SUBNET_IDS;
                        break;
                    case SECURITY_GROUPS:
                        if (securityGroups == null) securityGroups = new ArrayList<>();
                        securityGroups.add(item);
                        listKey = SECURITY_GROUPS;
                        break;
                    default:
                        throw invalid(value, "'" + key + "' is not a known key; use " + REGION + ", " + VPC_ID + ", " + SUBNET_IDS + " or " + SECURITY_GROUPS);
                }
            }

            if (region == null) {
                throw invalid(value, "it does not name a region");
            }

            SchedConfigAdditionalRegion additionalRegion = new SchedConfigAdditionalRegion().region(region);
            if (vpcId != null || subnetIds != null || securityGroups != null) {
                // The network fields are JsonNullable: set only the given ones so no explicit null is sent.
                SchedConfigNetwork network = new SchedConfigNetwork();
                if (vpcId != null) network.vpcId(vpcId);
                if (subnetIds != null) network.subnetIds(subnetIds);
                if (securityGroups != null) network.securityGroups(securityGroups);
                additionalRegion.network(network);
            }
            return additionalRegion;
        }

        private static TypeConversionException invalid(String value, String reason) {
            return new TypeConversionException("Invalid additional region '" + value + "': " + reason + ".");
        }
    }

    public static class AdvancedOptions {
        @Option(names = {"--arm64"}, description = "Enable ARM64 (Graviton) architecture EC2 instances to run compute jobs. Provides cost-effective compute with comparable performance to x86.")
        public Boolean arm64Enabled;

        @Option(names = {"--boot-disk-size"}, description = "EC2 instance boot disk size in GB. Controls the root volume size for compute instances. If absent, Platform defaults to 50 GB gp3 volume.")
        public Integer ebsBootSize;

        @Option(names = {"--ebs-encryption"}, description = "Encrypt the boot EBS volume of provisioned instances. Defaults to false if not specified.")
        public Boolean ebsEncrypted;

        @Option(names = {"--ebs-kms-key"}, description = "KMS key ARN used to encrypt the boot EBS volume. Only applied when EBS encryption is enabled (--ebs-encryption). When omitted, the account/region default EBS encryption key is used.")
        public String ebsKmsKeyId;

        @Option(names = {"--secrets-kms-key"}, description = "Customer-managed KMS key used to encrypt the temporary Secrets Manager secrets created for runs that use pipeline secrets. Accepts a key ARN or a key id. When omitted, the AWS-managed default Secrets Manager key is used.")
        public String secretsKmsKeyId;

        @Option(names = {"--ec2-key-pair"}, description = "EC2 key pair name for SSH access to running instances. The key pair must already exist in the specified region.")
        public String ec2KeyPair;

        @Option(names = {"--log-group"}, description = "CloudWatch Logs group where the compute environment logs are written. If absent, Platform uses /seqera/platform.")
        public String logGroup;

        @Option(names = {"--image-id"}, description = "AMI ID for launching EC2 instances. If omitted, Seqera-maintained default AMI is used. Use Seqera AMIs for best performance.")
        public String imageId;

        @Option(names = {"--instance-profile-arn"}, description = "IAM instance profile ARN used by EC2 instances to assume roles. If unspecified, Seqera provisions an ARN with sufficient permissions.")
        public String instanceProfileArn;

        @Option(names = {"--instance-type"}, description = "EC2 instance type (e.g., t3.medium, m5.large). If omitted, a default instance type is used.")
        public String instanceType;

        @Option(names = {"--security-groups"}, description = "Security group IDs for network access control. Comma-separated list defining firewall rules for EC2 instances.", split = ",")
        public List<String> securityGroups;

        @Deprecated
        @Option(names = {"--subnet-id"}, description = "DEPRECATED - Use '--subnet-ids' instead. VPC subnet ID for instance placement. Determines network isolation and internet access configuration.")
        public String subnetId;

        @Option(names = {"--subnet-ids"}, paramLabel = "<subnet>", description = "VPC subnet IDs for instance placement. Comma-separated list of subnets from a single VPC. The Nextflow head instance tries them in the given order, moving to the next one when a subnet or its Availability Zone has no capacity, so list subnets in different Availability Zones for resilience. With Intelligent Compute (--sched-enabled), task instances can use any of them. Mutually exclusive with --subnet-id.", split = ",")
        public List<String> subnetIds;

        @Option(names = {"--vpc-id"}, description = "VPC ID used to scope subnet and security-group selection. Determines the network in which EC2 instances are launched.")
        public String vpcId;
    }
}
