/********************************************************************************
 * Copyright (c) 2026 Contributors to the Eclipse Foundation
 *
 * See the NOTICE file(s) distributed with this work for additional
 * information regarding copyright ownership.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Apache License, Version 2.0 which is available at
 * https://www.apache.org/licenses/LICENSE-2.0.
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations
 * under the License.
 *
 * SPDX-License-Identifier: Apache-2.0
 * Assisted-By: Claude Code (claude-opus-5-6)
 ********************************************************************************/

package org.eclipse.tractusx.edc.tests.validators;

import jakarta.json.JsonObject;
import org.eclipse.edc.junit.annotations.EndToEndTest;
import org.eclipse.edc.junit.extensions.RuntimeExtension;
import org.eclipse.tractusx.edc.tests.participant.TransferParticipant;
import org.eclipse.tractusx.edc.tests.runtimes.PostgresExtension;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static io.restassured.http.ContentType.JSON;
import static jakarta.json.Json.createArrayBuilder;
import static jakarta.json.Json.createObjectBuilder;
import static org.eclipse.edc.jsonld.spi.JsonLdKeywords.CONTEXT;
import static org.eclipse.edc.jsonld.spi.JsonLdKeywords.ID;
import static org.eclipse.edc.jsonld.spi.JsonLdKeywords.TYPE;
import static org.eclipse.edc.spi.constants.CoreConstants.EDC_CONNECTOR_MANAGEMENT_CONTEXT_V2;
import static org.eclipse.edc.spi.constants.CoreConstants.EDC_NAMESPACE;
import static org.eclipse.tractusx.edc.tests.TestRuntimeConfiguration.CONSUMER_BPN;
import static org.eclipse.tractusx.edc.tests.TestRuntimeConfiguration.CONSUMER_DID;
import static org.eclipse.tractusx.edc.tests.TestRuntimeConfiguration.CONSUMER_NAME;
import static org.eclipse.tractusx.edc.tests.TestRuntimeConfiguration.DSP_2025;
import static org.eclipse.tractusx.edc.tests.TestRuntimeConfiguration.PROVIDER_BPN;
import static org.eclipse.tractusx.edc.tests.TestRuntimeConfiguration.PROVIDER_DID;
import static org.eclipse.tractusx.edc.tests.runtimes.Runtimes.pgRuntime;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

@EndToEndTest
public class ContractRequestAssignerValidatorTest {

    private static final TransferParticipant CONSUMER = TransferParticipant.Builder.newInstance()
            .name(CONSUMER_NAME)
            .id(CONSUMER_DID)
            .bpn(CONSUMER_BPN)
            .build();

    @RegisterExtension
    @Order(0)
    private static final PostgresExtension POSTGRES = new PostgresExtension(CONSUMER.getName());

    @RegisterExtension
    private static final RuntimeExtension CONSUMER_RUNTIME = pgRuntime(CONSUMER, POSTGRES);

    @ParameterizedTest
    @MethodSource("endpoints")
    void shouldFail_whenAssignerIsBpn(String version, String path) {
        CONSUMER.baseManagementRequest()
                .basePath(version)
                .contentType(JSON)
                .body(contractRequest(version, PROVIDER_BPN))
                .when()
                .post(path)
                .then()
                .log().ifValidationFails()
                .statusCode(400)
                .body("", hasSize(1))
                .body("[0].message", equalTo("policy.assigner must be the DID of the provider, but was '%s'".formatted(PROVIDER_BPN)));
    }

    @ParameterizedTest
    @MethodSource("endpoints")
    void shouldPass_whenAssignerIsDid(String version, String path) {
        CONSUMER.baseManagementRequest()
                .basePath(version)
                .contentType(JSON)
                .body(contractRequest(version, PROVIDER_DID))
                .when()
                .post(path)
                .then()
                .log().ifValidationFails()
                .statusCode(200)
                .body("'@id'", notNullValue());
    }

    private static Stream<Arguments> endpoints() {
        return Stream.of(
                arguments("/v3", "/contractnegotiations"),
                arguments("/v4", "/contractnegotiations"),
                arguments("/v3", "/edrs")
        );
    }

    private JsonObject contractRequest(String version, String assigner) {
        var context = createArrayBuilder();
        if ("/v4".equals(version)) {
            context.add(EDC_CONNECTOR_MANAGEMENT_CONTEXT_V2);
        } else {
            context.add("https://w3id.org/dspace/2025/1/odrl-profile.jsonld")
                    .add(createObjectBuilder().add("@vocab", EDC_NAMESPACE));
        }

        return createObjectBuilder()
                .add(CONTEXT, context)
                .add(TYPE, "ContractRequest")
                .add("counterPartyAddress", "http://localhost/provider")
                .add("protocol", DSP_2025)
                .add("policy", createObjectBuilder()
                        .add(TYPE, "Offer")
                        .add(ID, "offer-id")
                        .add("assigner", assigner)
                        .add("target", "asset-id")
                        .add("permission", createArrayBuilder().add(createObjectBuilder().add("action", "use"))))
                .build();
    }
}
