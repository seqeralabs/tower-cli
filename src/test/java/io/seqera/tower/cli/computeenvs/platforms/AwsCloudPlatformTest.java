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

package io.seqera.tower.cli.computeenvs.platforms;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.seqera.tower.ApiException;
import io.seqera.tower.cli.BaseCmdTest;
import io.seqera.tower.cli.commands.enums.OutputType;
import io.seqera.tower.cli.responses.computeenvs.ComputeEnvAdded;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockserver.client.MockServerClient;
import org.mockserver.model.MediaType;

import java.io.IOException;
import java.util.List;

import static io.seqera.tower.cli.commands.AbstractApiCmd.USER_WORKSPACE_NAME;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockserver.matchers.Times.exactly;
import static org.mockserver.model.HttpRequest.request;
import static org.mockserver.model.HttpResponse.response;
import static org.mockserver.model.JsonBody.json;

public class AwsCloudPlatformTest extends BaseCmdTest {

    @ParameterizedTest
    @EnumSource(OutputType.class)
    void testAdd(OutputType format, MockServerClient mock) {
        mock.reset();

        // given
        mock.when(
                request()
                        .withMethod("GET")
                        .withPath("/credentials")
                        .withQueryStringParameter("platformId", "aws-cloud"),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"credentials\":[{\"id\":\"6XfOhoztUq6de3Dw3X9LSb\",\"name\":\"aws\",\"description\":null,\"discriminator\":\"aws\",\"baseUrl\":null,\"category\":null,\"deleted\":null,\"lastUsed\":\"2021-09-08T18:20:46Z\",\"dateCreated\":\"2021-09-08T12:57:04Z\",\"lastUpdated\":\"2021-09-08T12:57:04Z\"}]}")
        );

        mock.when(
                request()
                        .withMethod("POST")
                        .withPath("/compute-envs")
                        .withBody(json("""
                                {
                                    "computeEnv": {
                                        "name": "my-aws-cloud-ce",
                                        "platform": "aws-cloud",
                                        "config": {
                                            "workDir": "s3://my-bucket",
                                            "region": "us-east-1",
                                            "fusion2Enabled": true,
                                            "waveEnabled": true,
                                            "schedEnabled": false
                                        },
                                        "credentialsId": "6XfOhoztUq6de3Dw3X9LSb"
                                    }
                                }""")),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"computeEnvId\":\"isnEDBLvHDAIteOEF44ow\"}")
        );

        // when
        var out = exec(format, mock, "compute-envs", "add", "aws-cloud",
                "--name", "my-aws-cloud-ce",
                "--work-dir", "s3://my-bucket",
                "--region", "us-east-1"
        );

        // then
        var expected = new ComputeEnvAdded("aws-cloud", "isnEDBLvHDAIteOEF44ow", "my-aws-cloud-ce", null, USER_WORKSPACE_NAME);
        assertOutput(format, out, expected);
    }

    @Test
    void testAddWithoutSecretsKmsKeyOmitsIt(MockServerClient mock) {
        mock.reset();

        // given
        mock.when(
                request().withMethod("GET").withPath("/credentials").withQueryStringParameter("platformId", "aws-cloud"), exactly(1)
        ).respond(
                response().withStatusCode(200).withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"credentials\":[{\"id\":\"6XfOhoztUq6de3Dw3X9LSb\",\"name\":\"aws\",\"discriminator\":\"aws\"}]}")
        );
        mock.when(
                request().withMethod("POST").withPath("/compute-envs"), exactly(1)
        ).respond(
                response().withStatusCode(200).withContentType(MediaType.APPLICATION_JSON).withBody("{\"computeEnvId\":\"isnEDBLvHDAIteOEF44ow\"}")
        );

        // when
        ExecOut out = exec(mock, "compute-envs", "add", "aws-cloud",
                "--name", "my-aws-cloud-ce",
                "--work-dir", "s3://my-bucket",
                "--region", "us-east-1",
                "--instance-type", "t3.medium"
        );

        // then: secretsKmsKeyId is JsonNullable, so an unset value must be omitted, not sent as null
        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
        String body = mock.retrieveRecordedRequests(request().withMethod("POST").withPath("/compute-envs"))[0].getBodyAsString();
        assertFalse(body.contains("secretsKmsKeyId"), body);
    }

    @Test
    void testAddWithAdvancedOptions(MockServerClient mock) throws IOException {
        mock.reset();

        // given
        mock.when(
                request()
                        .withMethod("GET")
                        .withPath("/credentials")
                        .withQueryStringParameter("platformId", "aws-cloud"),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"credentials\":[{\"id\":\"6XfOhoztUq6de3Dw3X9LSb\",\"name\":\"aws\",\"description\":null,\"discriminator\":\"aws\",\"baseUrl\":null,\"category\":null,\"deleted\":null,\"lastUsed\":\"2021-09-08T18:20:46Z\",\"dateCreated\":\"2021-09-08T12:57:04Z\",\"lastUpdated\":\"2021-09-08T12:57:04Z\"}]}")
        );

        mock.when(
                request()
                        .withMethod("POST")
                        .withPath("/compute-envs")
                        .withBody(json("""
                                {
                                    "computeEnv": {
                                        "name": "my-aws-cloud-advanced",
                                        "platform": "aws-cloud",
                                        "config": {
                                            "workDir": "s3://my-bucket",
                                            "region": "eu-west-1",
                                            "instanceType": "t3.medium",
                                            "logGroup": "/my/log-group",
                                            "imageId": "ami-12345678",
                                            "fusion2Enabled": true,
                                            "waveEnabled": true,
                                            "schedEnabled": false,
                                            "arm64Enabled": true,
                                            "ec2KeyPair": "my-key-pair",
                                            "ebsBootSize": 100,
                                            "instanceProfileArn": "arn:aws:iam::123456789012:instance-profile/my-profile",
                                            "vpcId": "vpc-12345678",
                                            "subnetIds": ["subnet-12345678", "subnet-87654321"],
                                            "securityGroups": ["sg-12345678", "sg-87654321"],
                                            "allowBuckets": ["s3://bucket1", "s3://bucket2"]
                                        },
                                        "credentialsId": "6XfOhoztUq6de3Dw3X9LSb"
                                    }
                                }""")),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"computeEnvId\":\"isnEDBLvHDAIteOEF44ow\"}")
        );

        // when
        ExecOut out = exec(mock, "compute-envs", "add", "aws-cloud",
                "-n", "my-aws-cloud-advanced",
                "--work-dir", "s3://my-bucket",
                "-r", "eu-west-1",
                "--allow-buckets", "s3://bucket1,s3://bucket2",
                "--instance-type", "t3.medium",
                "--log-group", "/my/log-group",
                "--image-id", "ami-12345678",
                "--arm64",
                "--ec2-key-pair", "my-key-pair",
                "--boot-disk-size", "100",
                "--instance-profile-arn", "arn:aws:iam::123456789012:instance-profile/my-profile",
                "--vpc-id", "vpc-12345678",
                "--subnet-ids", "subnet-12345678,subnet-87654321",
                "--security-groups", "sg-12345678,sg-87654321"
        );

        // then
        var expected = new ComputeEnvAdded("aws-cloud", "isnEDBLvHDAIteOEF44ow", "my-aws-cloud-advanced", null, USER_WORKSPACE_NAME);
        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
        assertEquals(expected.toString(), out.stdOut);
    }

    @Test
    void testAddWithDeprecatedSubnetId(MockServerClient mock) throws IOException {
        mock.reset();

        // given
        mock.when(
                request()
                        .withMethod("GET")
                        .withPath("/credentials")
                        .withQueryStringParameter("platformId", "aws-cloud"),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"credentials\":[{\"id\":\"6XfOhoztUq6de3Dw3X9LSb\",\"name\":\"aws\",\"description\":null,\"discriminator\":\"aws\",\"baseUrl\":null,\"category\":null,\"deleted\":null,\"lastUsed\":\"2021-09-08T18:20:46Z\",\"dateCreated\":\"2021-09-08T12:57:04Z\",\"lastUpdated\":\"2021-09-08T12:57:04Z\"}]}")
        );

        mock.when(
                request()
                        .withMethod("POST")
                        .withPath("/compute-envs")
                        .withBody(json("""
                                {
                                    "computeEnv": {
                                        "name": "my-aws-cloud-subnet",
                                        "platform": "aws-cloud",
                                        "config": {
                                            "workDir": "s3://my-bucket",
                                            "region": "us-east-1",
                                            "fusion2Enabled": true,
                                            "waveEnabled": true,
                                            "schedEnabled": false,
                                            "subnetId": "subnet-12345678"
                                        },
                                        "credentialsId": "6XfOhoztUq6de3Dw3X9LSb"
                                    }
                                }""")),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"computeEnvId\":\"isnEDBLvHDAIteOEF44ow\"}")
        );

        // when
        ExecOut out = exec(mock, "compute-envs", "add", "aws-cloud",
                "-n", "my-aws-cloud-subnet",
                "--work-dir", "s3://my-bucket",
                "-r", "us-east-1",
                "--subnet-id", "subnet-12345678"
        );

        // then
        var expected = new ComputeEnvAdded("aws-cloud", "isnEDBLvHDAIteOEF44ow", "my-aws-cloud-subnet", null, USER_WORKSPACE_NAME);
        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
        assertEquals(expected.toString(), out.stdOut);
    }

    @Test
    void testAddWithBothSubnetOptionsFails(MockServerClient mock) throws IOException {
        mock.reset();

        // given
        mock.when(
                request()
                        .withMethod("GET")
                        .withPath("/credentials")
                        .withQueryStringParameter("platformId", "aws-cloud"),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"credentials\":[{\"id\":\"6XfOhoztUq6de3Dw3X9LSb\",\"name\":\"aws\",\"description\":null,\"discriminator\":\"aws\",\"baseUrl\":null,\"category\":null,\"deleted\":null,\"lastUsed\":\"2021-09-08T18:20:46Z\",\"dateCreated\":\"2021-09-08T12:57:04Z\",\"lastUpdated\":\"2021-09-08T12:57:04Z\"}]}")
        );

        // when
        ExecOut out = exec(mock, "compute-envs", "add", "aws-cloud",
                "-n", "my-aws-cloud-subnet",
                "--work-dir", "s3://my-bucket",
                "-r", "us-east-1",
                "--subnet-id", "subnet-12345678",
                "--subnet-ids", "subnet-87654321"
        );

        // then — CLI rejects the ambiguous combination
        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
        assertTrue(out.stdErr.contains("mutually exclusive"));
    }

    @Test
    void testAddKeepsSubnetOrder(MockServerClient mock) throws IOException {
        mock.reset();

        // given
        mock.when(
                request().withMethod("GET").withPath("/credentials").withQueryStringParameter("platformId", "aws-cloud"), exactly(1)
        ).respond(
                response().withStatusCode(200).withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"credentials\":[{\"id\":\"6XfOhoztUq6de3Dw3X9LSb\",\"name\":\"aws\",\"discriminator\":\"aws\"}]}")
        );
        mock.when(
                request().withMethod("POST").withPath("/compute-envs"), exactly(1)
        ).respond(
                response().withStatusCode(200).withContentType(MediaType.APPLICATION_JSON).withBody("{\"computeEnvId\":\"isnEDBLvHDAIteOEF44ow\"}")
        );

        // when
        ExecOut out = exec(mock, "compute-envs", "add", "aws-cloud",
                "-n", "my-aws-cloud-multi-subnet",
                "--work-dir", "s3://my-bucket",
                "-r", "eu-west-1",
                "--subnet-ids", "subnet-c,subnet-a,subnet-b"
        );

        // then: the head instance tries the subnets in this order, so it must reach Platform unchanged
        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
        String body = mock.retrieveRecordedRequests(request().withMethod("POST").withPath("/compute-envs"))[0].getBodyAsString();
        ObjectMapper mapper = new ObjectMapper();
        JsonNode subnetIds = mapper.readTree(body).at("/computeEnv/config/subnetIds");
        assertEquals(List.of("subnet-c", "subnet-a", "subnet-b"), mapper.treeToValue(subnetIds, List.class));
    }

    @Test
    void testAddShowsSubnetValidationError(MockServerClient mock) {
        mock.reset();

        // given
        mock.when(
                request().withMethod("GET").withPath("/credentials").withQueryStringParameter("platformId", "aws-cloud"), exactly(1)
        ).respond(
                response().withStatusCode(200).withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"credentials\":[{\"id\":\"6XfOhoztUq6de3Dw3X9LSb\",\"name\":\"aws\",\"discriminator\":\"aws\"}]}")
        );
        String apiError = "{\"message\":\"The subnets belong to different VPCs: subnet-a (vpc-1), subnet-b (vpc-2). Select subnets from a single VPC.\"}";
        mock.when(
                request().withMethod("POST").withPath("/compute-envs"), exactly(1)
        ).respond(
                response().withStatusCode(400).withContentType(MediaType.APPLICATION_JSON).withBody(apiError)
        );

        // when
        ExecOut out = exec(mock, "compute-envs", "add", "aws-cloud",
                "-n", "my-aws-cloud-multi-subnet",
                "--work-dir", "s3://my-bucket",
                "-r", "eu-west-1",
                "--subnet-ids", "subnet-a,subnet-b"
        );

        // then: Platform validates the subnets, and its message tells the user what to fix
        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
        assertEquals(errorMessage(out.app, new ApiException(400, "", null, apiError)), out.stdErr);
    }

    @Test
    void testAddWithEbsEncryption(MockServerClient mock) throws IOException {
        mock.reset();

        // given
        mock.when(
                request()
                        .withMethod("GET")
                        .withPath("/credentials")
                        .withQueryStringParameter("platformId", "aws-cloud"),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"credentials\":[{\"id\":\"6XfOhoztUq6de3Dw3X9LSb\",\"name\":\"aws\",\"description\":null,\"discriminator\":\"aws\",\"baseUrl\":null,\"category\":null,\"deleted\":null,\"lastUsed\":\"2021-09-08T18:20:46Z\",\"dateCreated\":\"2021-09-08T12:57:04Z\",\"lastUpdated\":\"2021-09-08T12:57:04Z\"}]}")
        );

        mock.when(
                request()
                        .withMethod("POST")
                        .withPath("/compute-envs")
                        .withBody(json("""
                                {
                                    "computeEnv": {
                                        "name": "my-aws-cloud-ebs",
                                        "platform": "aws-cloud",
                                        "config": {
                                            "workDir": "s3://my-bucket",
                                            "region": "us-east-1",
                                            "fusion2Enabled": true,
                                            "waveEnabled": true,
                                            "schedEnabled": false,
                                            "ebsEncrypted": true,
                                            "ebsKmsKeyId": "arn:aws:kms:us-east-1:123456789012:key/abcd-1234"
                                        },
                                        "credentialsId": "6XfOhoztUq6de3Dw3X9LSb"
                                    }
                                }""")),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"computeEnvId\":\"isnEDBLvHDAIteOEF44ow\"}")
        );

        // when
        ExecOut out = exec(mock, "compute-envs", "add", "aws-cloud",
                "-n", "my-aws-cloud-ebs",
                "--work-dir", "s3://my-bucket",
                "-r", "us-east-1",
                "--ebs-encryption",
                "--ebs-kms-key", "arn:aws:kms:us-east-1:123456789012:key/abcd-1234"
        );

        // then
        var expected = new ComputeEnvAdded("aws-cloud", "isnEDBLvHDAIteOEF44ow", "my-aws-cloud-ebs", null, USER_WORKSPACE_NAME);
        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
        assertEquals(expected.toString(), out.stdOut);
    }

    @Test
    void testAddWithSecretsKmsKey(MockServerClient mock) throws IOException {
        mock.reset();

        // given
        mock.when(
                request()
                        .withMethod("GET")
                        .withPath("/credentials")
                        .withQueryStringParameter("platformId", "aws-cloud"),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"credentials\":[{\"id\":\"6XfOhoztUq6de3Dw3X9LSb\",\"name\":\"aws\",\"description\":null,\"discriminator\":\"aws\",\"baseUrl\":null,\"category\":null,\"deleted\":null,\"lastUsed\":\"2021-09-08T18:20:46Z\",\"dateCreated\":\"2021-09-08T12:57:04Z\",\"lastUpdated\":\"2021-09-08T12:57:04Z\"}]}")
        );

        mock.when(
                request()
                        .withMethod("POST")
                        .withPath("/compute-envs")
                        .withBody(json("""
                                {
                                    "computeEnv": {
                                        "name": "my-aws-cloud-secrets-kms",
                                        "platform": "aws-cloud",
                                        "config": {
                                            "workDir": "s3://my-bucket",
                                            "region": "us-east-1",
                                            "fusion2Enabled": true,
                                            "waveEnabled": true,
                                            "schedEnabled": false,
                                            "secretsKmsKeyId": "arn:aws:kms:us-east-1:123456789012:key/abcd-1234"
                                        },
                                        "credentialsId": "6XfOhoztUq6de3Dw3X9LSb"
                                    }
                                }""")),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"computeEnvId\":\"isnEDBLvHDAIteOEF44ow\"}")
        );

        // when
        ExecOut out = exec(mock, "compute-envs", "add", "aws-cloud",
                "-n", "my-aws-cloud-secrets-kms",
                "--work-dir", "s3://my-bucket",
                "-r", "us-east-1",
                "--secrets-kms-key", "arn:aws:kms:us-east-1:123456789012:key/abcd-1234"
        );

        // then
        var expected = new ComputeEnvAdded("aws-cloud", "isnEDBLvHDAIteOEF44ow", "my-aws-cloud-secrets-kms", null, USER_WORKSPACE_NAME);
        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
        assertEquals(expected.toString(), out.stdOut);
    }

    @Test
    void testAddWithEbsKmsKeyWithoutEncryptionFails(MockServerClient mock) throws IOException {
        mock.reset();

        // given
        mock.when(
                request()
                        .withMethod("GET")
                        .withPath("/credentials")
                        .withQueryStringParameter("platformId", "aws-cloud"),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"credentials\":[{\"id\":\"6XfOhoztUq6de3Dw3X9LSb\",\"name\":\"aws\",\"description\":null,\"discriminator\":\"aws\",\"baseUrl\":null,\"category\":null,\"deleted\":null,\"lastUsed\":\"2021-09-08T18:20:46Z\",\"dateCreated\":\"2021-09-08T12:57:04Z\",\"lastUpdated\":\"2021-09-08T12:57:04Z\"}]}")
        );

        // when
        ExecOut out = exec(mock, "compute-envs", "add", "aws-cloud",
                "-n", "my-aws-cloud-ebs",
                "--work-dir", "s3://my-bucket",
                "-r", "us-east-1",
                "--ebs-kms-key", "arn:aws:kms:us-east-1:123456789012:key/abcd-1234"
        );

        // then — CLI rejects the KMS key without encryption enabled
        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
        assertTrue(out.stdErr.contains("EBS KMS key requires EBS encryption to be enabled"));
    }

    @Test
    void testAddWithSchedEnabled(MockServerClient mock) throws IOException {
        mock.reset();

        // given
        mock.when(
                request()
                        .withMethod("GET")
                        .withPath("/credentials")
                        .withQueryStringParameter("platformId", "aws-cloud"),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"credentials\":[{\"id\":\"6XfOhoztUq6de3Dw3X9LSb\",\"name\":\"aws\",\"description\":null,\"discriminator\":\"aws\",\"baseUrl\":null,\"category\":null,\"deleted\":null,\"lastUsed\":\"2021-09-08T18:20:46Z\",\"dateCreated\":\"2021-09-08T12:57:04Z\",\"lastUpdated\":\"2021-09-08T12:57:04Z\"}]}")
        );

        mock.when(
                request()
                        .withMethod("POST")
                        .withPath("/compute-envs")
                        .withBody(json("""
                                {
                                    "computeEnv": {
                                        "name": "my-aws-cloud-sched",
                                        "platform": "aws-cloud",
                                        "config": {
                                            "workDir": "s3://my-bucket",
                                            "region": "us-east-1",
                                            "fusion2Enabled": true,
                                            "waveEnabled": true,
                                            "schedEnabled": true
                                        },
                                        "credentialsId": "6XfOhoztUq6de3Dw3X9LSb"
                                    }
                                }""")),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"computeEnvId\":\"isnEDBLvHDAIteOEF44ow\"}")
        );

        // when
        ExecOut out = exec(mock, "compute-envs", "add", "aws-cloud",
                "-n", "my-aws-cloud-sched",
                "--work-dir", "s3://my-bucket",
                "-r", "us-east-1",
                "--sched-enabled"
        );

        // then
        var expected = new ComputeEnvAdded("aws-cloud", "isnEDBLvHDAIteOEF44ow", "my-aws-cloud-sched", null, USER_WORKSPACE_NAME);
        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
        assertEquals(expected.toString(), out.stdOut);
    }

    @Test
    void testAddWithProvisioningModel(MockServerClient mock) throws IOException {
        mock.reset();

        // given
        mock.when(
                request()
                        .withMethod("GET")
                        .withPath("/credentials")
                        .withQueryStringParameter("platformId", "aws-cloud"),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"credentials\":[{\"id\":\"6XfOhoztUq6de3Dw3X9LSb\",\"name\":\"aws\",\"description\":null,\"discriminator\":\"aws\",\"baseUrl\":null,\"category\":null,\"deleted\":null,\"lastUsed\":\"2021-09-08T18:20:46Z\",\"dateCreated\":\"2021-09-08T12:57:04Z\",\"lastUpdated\":\"2021-09-08T12:57:04Z\"}]}")
        );

        mock.when(
                request()
                        .withMethod("POST")
                        .withPath("/compute-envs")
                        .withBody(json("""
                                {
                                    "computeEnv": {
                                        "name": "my-aws-cloud-sched-pm",
                                        "platform": "aws-cloud",
                                        "config": {
                                            "workDir": "s3://my-bucket",
                                            "region": "us-east-1",
                                            "fusion2Enabled": true,
                                            "waveEnabled": true,
                                            "schedEnabled": true,
                                            "schedConfig": {
                                                "provisioningModel": "spot"
                                            }
                                        },
                                        "credentialsId": "6XfOhoztUq6de3Dw3X9LSb"
                                    }
                                }""")),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"computeEnvId\":\"isnEDBLvHDAIteOEF44ow\"}")
        );

        // when
        ExecOut out = exec(mock, "compute-envs", "add", "aws-cloud",
                "-n", "my-aws-cloud-sched-pm",
                "--work-dir", "s3://my-bucket",
                "-r", "us-east-1",
                "--sched-enabled",
                "--provisioning-model", "SPOT"
        );

        // then
        var expected = new ComputeEnvAdded("aws-cloud", "isnEDBLvHDAIteOEF44ow", "my-aws-cloud-sched-pm", null, USER_WORKSPACE_NAME);
        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
        assertEquals(expected.toString(), out.stdOut);
    }

    @Test
    void testAddWithSchedMachineTypes(MockServerClient mock) throws IOException {
        mock.reset();

        // given
        mock.when(
                request()
                        .withMethod("GET")
                        .withPath("/credentials")
                        .withQueryStringParameter("platformId", "aws-cloud"),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"credentials\":[{\"id\":\"6XfOhoztUq6de3Dw3X9LSb\",\"name\":\"aws\",\"description\":null,\"discriminator\":\"aws\",\"baseUrl\":null,\"category\":null,\"deleted\":null,\"lastUsed\":\"2021-09-08T18:20:46Z\",\"dateCreated\":\"2021-09-08T12:57:04Z\",\"lastUpdated\":\"2021-09-08T12:57:04Z\"}]}")
        );

        mock.when(
                request()
                        .withMethod("POST")
                        .withPath("/compute-envs")
                        .withBody(json("""
                                {
                                    "computeEnv": {
                                        "name": "my-aws-cloud-sched-mt",
                                        "platform": "aws-cloud",
                                        "config": {
                                            "workDir": "s3://my-bucket",
                                            "region": "us-east-1",
                                            "fusion2Enabled": true,
                                            "waveEnabled": true,
                                            "schedEnabled": true,
                                            "schedConfig": {
                                                "machineTypes": ["m5.xlarge", "c5.2xlarge"]
                                            }
                                        },
                                        "credentialsId": "6XfOhoztUq6de3Dw3X9LSb"
                                    }
                                }""")),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"computeEnvId\":\"isnEDBLvHDAIteOEF44ow\"}")
        );

        // when
        ExecOut out = exec(mock, "compute-envs", "add", "aws-cloud",
                "-n", "my-aws-cloud-sched-mt",
                "--work-dir", "s3://my-bucket",
                "-r", "us-east-1",
                "--sched-enabled",
                "--sched-machine-types", "m5.xlarge,c5.2xlarge"
        );

        // then
        var expected = new ComputeEnvAdded("aws-cloud", "isnEDBLvHDAIteOEF44ow", "my-aws-cloud-sched-mt", null, USER_WORKSPACE_NAME);
        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
        assertEquals(expected.toString(), out.stdOut);
    }

    @Test
    void testAddWithSchedEnabledForbidden(MockServerClient mock) throws IOException {
        mock.reset();

        // given
        mock.when(
                request()
                        .withMethod("GET")
                        .withPath("/credentials")
                        .withQueryStringParameter("platformId", "aws-cloud"),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"credentials\":[{\"id\":\"6XfOhoztUq6de3Dw3X9LSb\",\"name\":\"aws\",\"description\":null,\"discriminator\":\"aws\",\"baseUrl\":null,\"category\":null,\"deleted\":null,\"lastUsed\":\"2021-09-08T18:20:46Z\",\"dateCreated\":\"2021-09-08T12:57:04Z\",\"lastUpdated\":\"2021-09-08T12:57:04Z\"}]}")
        );

        mock.when(
                request()
                        .withMethod("POST")
                        .withPath("/compute-envs"),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(403)
        );

        // when
        ExecOut out = exec(mock, "compute-envs", "add", "aws-cloud",
                "-n", "my-aws-cloud-sched",
                "--work-dir", "s3://my-bucket",
                "-r", "us-east-1",
                "--sched-enabled"
        );

        // then — backend rejected due to feature flag not being enabled
        assertEquals("", out.stdOut);
        assertEquals(1, out.exitCode);
        assertTrue(out.stdErr.contains("ERROR"));
    }

    @Test
    void testAddWithProvisioningModelWithoutSchedEnabled(MockServerClient mock) throws IOException {
        mock.reset();

        // given
        mock.when(
                request()
                        .withMethod("GET")
                        .withPath("/credentials")
                        .withQueryStringParameter("platformId", "aws-cloud"),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"credentials\":[{\"id\":\"6XfOhoztUq6de3Dw3X9LSb\",\"name\":\"aws\",\"description\":null,\"discriminator\":\"aws\",\"baseUrl\":null,\"category\":null,\"deleted\":null,\"lastUsed\":\"2021-09-08T18:20:46Z\",\"dateCreated\":\"2021-09-08T12:57:04Z\",\"lastUpdated\":\"2021-09-08T12:57:04Z\"}]}")
        );

        mock.when(
                request()
                        .withMethod("POST")
                        .withPath("/compute-envs")
                        .withBody(json("""
                                {
                                    "computeEnv": {
                                        "name": "my-aws-cloud-sched-no-enable",
                                        "platform": "aws-cloud",
                                        "config": {
                                            "workDir": "s3://my-bucket",
                                            "region": "us-east-1",
                                            "schedEnabled": false,
                                            "schedConfig": {
                                                "provisioningModel": "spot"
                                            }
                                        },
                                        "credentialsId": "6XfOhoztUq6de3Dw3X9LSb"
                                    }
                                }""")),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"computeEnvId\":\"isnEDBLvHDAIteOEF44ow\"}")
        );

        // when — a scheduler option without --sched-enabled must not throw
        ExecOut out = exec(mock, "compute-envs", "add", "aws-cloud",
                "-n", "my-aws-cloud-sched-no-enable",
                "--work-dir", "s3://my-bucket",
                "-r", "us-east-1",
                "--provisioning-model", "SPOT"
        );

        // then
        var expected = new ComputeEnvAdded("aws-cloud", "isnEDBLvHDAIteOEF44ow", "my-aws-cloud-sched-no-enable", null, USER_WORKSPACE_NAME);
        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
        assertEquals(expected.toString(), out.stdOut);
    }

    @Test
    void testAddWithFusionMetricsEnabled(MockServerClient mock) throws IOException {
        mock.reset();

        // given
        mock.when(
                request()
                        .withMethod("GET")
                        .withPath("/credentials")
                        .withQueryStringParameter("platformId", "aws-cloud"),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"credentials\":[{\"id\":\"6XfOhoztUq6de3Dw3X9LSb\",\"name\":\"aws\",\"description\":null,\"discriminator\":\"aws\",\"baseUrl\":null,\"category\":null,\"deleted\":null,\"lastUsed\":\"2021-09-08T18:20:46Z\",\"dateCreated\":\"2021-09-08T12:57:04Z\",\"lastUpdated\":\"2021-09-08T12:57:04Z\"}]}")
        );

        mock.when(
                request()
                        .withMethod("POST")
                        .withPath("/compute-envs")
                        .withBody(json("""
                                {
                                    "computeEnv": {
                                        "name": "my-aws-cloud-fm",
                                        "platform": "aws-cloud",
                                        "fusionMetricsCollectionEnabled": true,
                                        "config": {
                                            "workDir": "s3://my-bucket",
                                            "region": "us-east-1"
                                        },
                                        "credentialsId": "6XfOhoztUq6de3Dw3X9LSb"
                                    }
                                }""")),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"computeEnvId\":\"isnEDBLvHDAIteOEF44ow\"}")
        );

        // when
        ExecOut out = exec(mock, "compute-envs", "add", "aws-cloud",
                "-n", "my-aws-cloud-fm",
                "--work-dir", "s3://my-bucket",
                "-r", "us-east-1",
                "--fusion-metrics-collection"
        );

        // then
        var expected = new ComputeEnvAdded("aws-cloud", "isnEDBLvHDAIteOEF44ow", "my-aws-cloud-fm", null, USER_WORKSPACE_NAME);
        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
        assertEquals(expected.toString(), out.stdOut);
    }

    @Test
    void testAddWithFusionMetricsDisabled(MockServerClient mock) throws IOException {
        mock.reset();

        // given
        mock.when(
                request()
                        .withMethod("GET")
                        .withPath("/credentials")
                        .withQueryStringParameter("platformId", "aws-cloud"),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"credentials\":[{\"id\":\"6XfOhoztUq6de3Dw3X9LSb\",\"name\":\"aws\",\"description\":null,\"discriminator\":\"aws\",\"baseUrl\":null,\"category\":null,\"deleted\":null,\"lastUsed\":\"2021-09-08T18:20:46Z\",\"dateCreated\":\"2021-09-08T12:57:04Z\",\"lastUpdated\":\"2021-09-08T12:57:04Z\"}]}")
        );

        mock.when(
                request()
                        .withMethod("POST")
                        .withPath("/compute-envs")
                        .withBody(json("""
                                {
                                    "computeEnv": {
                                        "name": "my-aws-cloud-fm-off",
                                        "platform": "aws-cloud",
                                        "fusionMetricsCollectionEnabled": false,
                                        "config": {
                                            "workDir": "s3://my-bucket",
                                            "region": "us-east-1"
                                        },
                                        "credentialsId": "6XfOhoztUq6de3Dw3X9LSb"
                                    }
                                }""")),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"computeEnvId\":\"isnEDBLvHDAIteOEF44ow\"}")
        );

        // when
        ExecOut out = exec(mock, "compute-envs", "add", "aws-cloud",
                "-n", "my-aws-cloud-fm-off",
                "--work-dir", "s3://my-bucket",
                "-r", "us-east-1",
                "--no-fusion-metrics-collection"
        );

        // then
        var expected = new ComputeEnvAdded("aws-cloud", "isnEDBLvHDAIteOEF44ow", "my-aws-cloud-fm-off", null, USER_WORKSPACE_NAME);
        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
        assertEquals(expected.toString(), out.stdOut);
    }

    @Test
    void testAddWithSchedAdditionalRegions(MockServerClient mock) throws IOException {
        mock.reset();

        // given
        mock.when(
                request()
                        .withMethod("GET")
                        .withPath("/credentials")
                        .withQueryStringParameter("platformId", "aws-cloud"),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"credentials\":[{\"id\":\"6XfOhoztUq6de3Dw3X9LSb\",\"name\":\"aws\",\"description\":null,\"discriminator\":\"aws\",\"baseUrl\":null,\"category\":null,\"deleted\":null,\"lastUsed\":\"2021-09-08T18:20:46Z\",\"dateCreated\":\"2021-09-08T12:57:04Z\",\"lastUpdated\":\"2021-09-08T12:57:04Z\"}]}")
        );

        mock.when(
                request()
                        .withMethod("POST")
                        .withPath("/compute-envs")
                        .withBody(json("""
                                {
                                    "computeEnv": {
                                        "name": "my-aws-cloud-sched-ar",
                                        "platform": "aws-cloud",
                                        "config": {
                                            "workDir": "s3://my-bucket",
                                            "region": "eu-west-1",
                                            "fusion2Enabled": true,
                                            "waveEnabled": true,
                                            "schedEnabled": true,
                                            "schedConfig": {
                                                "additionalRegions": [
                                                    { "region": "eu-west-2" },
                                                    {
                                                        "region": "eu-central-1",
                                                        "network": {
                                                            "vpcId": "vpc-0abc",
                                                            "subnetIds": ["subnet-a", "subnet-b"],
                                                            "securityGroups": ["sg-1"]
                                                        }
                                                    }
                                                ]
                                            }
                                        },
                                        "credentialsId": "6XfOhoztUq6de3Dw3X9LSb"
                                    }
                                }""")),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"computeEnvId\":\"isnEDBLvHDAIteOEF44ow\"}")
        );

        // when
        ExecOut out = exec(mock, "compute-envs", "add", "aws-cloud",
                "-n", "my-aws-cloud-sched-ar",
                "--work-dir", "s3://my-bucket",
                "-r", "eu-west-1",
                "--sched-enabled",
                "--sched-additional-region", "eu-west-2",
                "--sched-additional-region", "eu-central-1,vpc-id=vpc-0abc,subnet-ids=subnet-a,subnet-b,security-groups=sg-1"
        );

        // then
        var expected = new ComputeEnvAdded("aws-cloud", "isnEDBLvHDAIteOEF44ow", "my-aws-cloud-sched-ar", null, USER_WORKSPACE_NAME);
        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
        assertEquals(expected.toString(), out.stdOut);
    }

    @Test
    void testAddWithSchedAdditionalRegionNetworkOnlySendsGivenFields(MockServerClient mock) throws IOException {
        mock.reset();

        // given
        mock.when(
                request()
                        .withMethod("GET")
                        .withPath("/credentials")
                        .withQueryStringParameter("platformId", "aws-cloud"),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"credentials\":[{\"id\":\"6XfOhoztUq6de3Dw3X9LSb\",\"name\":\"aws\",\"description\":null,\"discriminator\":\"aws\",\"baseUrl\":null,\"category\":null,\"deleted\":null,\"lastUsed\":\"2021-09-08T18:20:46Z\",\"dateCreated\":\"2021-09-08T12:57:04Z\",\"lastUpdated\":\"2021-09-08T12:57:04Z\"}]}")
        );

        mock.when(
                request()
                        .withMethod("POST")
                        .withPath("/compute-envs")
                        .withBody(json("""
                                {
                                    "computeEnv": {
                                        "name": "my-aws-cloud-sched-ar-subnets",
                                        "platform": "aws-cloud",
                                        "config": {
                                            "workDir": "s3://my-bucket",
                                            "region": "eu-west-1",
                                            "schedEnabled": true,
                                            "schedConfig": {
                                                "additionalRegions": [
                                                    {
                                                        "region": "eu-west-2",
                                                        "network": { "subnetIds": ["subnet-x"] }
                                                    }
                                                ]
                                            }
                                        },
                                        "credentialsId": "6XfOhoztUq6de3Dw3X9LSb"
                                    }
                                }""")),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"computeEnvId\":\"isnEDBLvHDAIteOEF44ow\"}")
        );

        // when
        ExecOut out = exec(mock, "compute-envs", "add", "aws-cloud",
                "-n", "my-aws-cloud-sched-ar-subnets",
                "--work-dir", "s3://my-bucket",
                "-r", "eu-west-1",
                "--sched-enabled",
                "--sched-additional-region", "region=eu-west-2,subnet-ids=subnet-x"
        );

        // then
        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);

        // network keys that were not given must not be sent, not even as null
        String body = mock.retrieveRecordedRequests(request().withMethod("POST").withPath("/compute-envs"))[0].getBodyAsString();
        assertFalse(body.contains("vpcId"), body);
        assertFalse(body.contains("securityGroups"), body);
    }

    @Test
    void testAddWithoutSchedAdditionalRegionsDoesNotSendThem(MockServerClient mock) throws IOException {
        mock.reset();

        // given
        mock.when(
                request()
                        .withMethod("GET")
                        .withPath("/credentials")
                        .withQueryStringParameter("platformId", "aws-cloud"),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"credentials\":[{\"id\":\"6XfOhoztUq6de3Dw3X9LSb\",\"name\":\"aws\",\"description\":null,\"discriminator\":\"aws\",\"baseUrl\":null,\"category\":null,\"deleted\":null,\"lastUsed\":\"2021-09-08T18:20:46Z\",\"dateCreated\":\"2021-09-08T12:57:04Z\",\"lastUpdated\":\"2021-09-08T12:57:04Z\"}]}")
        );

        mock.when(
                request()
                        .withMethod("POST")
                        .withPath("/compute-envs"),
                exactly(1)
        ).respond(
                response()
                        .withStatusCode(200)
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody("{\"computeEnvId\":\"isnEDBLvHDAIteOEF44ow\"}")
        );

        // when
        ExecOut out = exec(mock, "compute-envs", "add", "aws-cloud",
                "-n", "my-aws-cloud-sched-no-ar",
                "--work-dir", "s3://my-bucket",
                "-r", "eu-west-1",
                "--sched-enabled",
                "--provisioning-model", "SPOT"
        );

        // then
        assertEquals("", out.stdErr);
        assertEquals(0, out.exitCode);
        String body = mock.retrieveRecordedRequests(request().withMethod("POST").withPath("/compute-envs"))[0].getBodyAsString();
        assertFalse(body.contains("additionalRegions"), body);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "vpc-id=vpc-1",
            "eu-west-2,region=eu-west-3",
            "eu-west-2,vpc-id=vpc-1,vpc-id=vpc-2",
            "eu-west-2,zone=a",
            "eu-west-2,vpc-id=",
            "eu-west-2,vpc-id=vpc-1,vpc-2",
            "eu-west-2,subnet-ids=subnet-a,,subnet-b"
    })
    void testAddWithInvalidSchedAdditionalRegion(String value, MockServerClient mock) {
        mock.reset();

        // when
        ExecOut out = exec(mock, "compute-envs", "add", "aws-cloud",
                "-n", "my-aws-cloud-sched-bad-ar",
                "--work-dir", "s3://my-bucket",
                "-r", "eu-west-1",
                "--sched-enabled",
                "--sched-additional-region", value
        );

        // then
        assertEquals("", out.stdOut);
        assertTrue(out.exitCode != 0);
        assertTrue(out.stdErr.contains("--sched-additional-region"), out.stdErr);
    }
}
