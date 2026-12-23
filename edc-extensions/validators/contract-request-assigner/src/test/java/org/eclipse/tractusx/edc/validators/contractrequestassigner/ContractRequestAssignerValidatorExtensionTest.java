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

package org.eclipse.tractusx.edc.validators.contractrequestassigner;

import jakarta.json.Json;
import jakarta.json.JsonArrayBuilder;
import jakarta.json.JsonObject;
import org.eclipse.edc.boot.system.injection.ObjectFactory;
import org.eclipse.edc.junit.extensions.DependencyInjectionExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.eclipse.edc.validator.spi.JsonObjectValidatorRegistry;
import org.eclipse.edc.validator.spi.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.eclipse.edc.connector.controlplane.contract.spi.types.negotiation.ContractRequest.CONTRACT_REQUEST_TYPE;
import static org.eclipse.edc.connector.controlplane.contract.spi.types.negotiation.ContractRequest.POLICY;
import static org.eclipse.edc.jsonld.spi.JsonLdKeywords.ID;
import static org.eclipse.edc.jsonld.spi.PropertyAndTypeNames.ODRL_ASSIGNER_ATTRIBUTE;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@ExtendWith(DependencyInjectionExtension.class)
class ContractRequestAssignerValidatorExtensionTest {

    private final JsonObjectValidatorRegistry registry = mock();
    private Validator<JsonObject> validator;

    @BeforeEach
    void setup(ServiceExtensionContext context, ObjectFactory factory) {
        context.registerService(JsonObjectValidatorRegistry.class, registry);
        factory.constructInstance(ContractRequestAssignerValidatorExtension.class).initialize(context);

        ArgumentCaptor<Validator<JsonObject>> captor = ArgumentCaptor.captor();
        verify(registry).register(eq(CONTRACT_REQUEST_TYPE), captor.capture());
        validator = captor.getValue();
    }

    @Test
    void shouldSucceed_whenAssignerIsDid() {
        var result = validator.validate(contractRequest("did:web:provider"));

        assertThat(result.succeeded()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"BPNL000000000001", "DID:web:provider"})
    void shouldFail_whenAssignerIsNotDid(String assigner) {
        var result = validator.validate(contractRequest(assigner));

        assertThat(result.failed()).isTrue();
        assertThat(result.getFailure().getViolations()).hasSize(1);
        var violation = result.getFailure().getViolations().get(0);
        assertThat(violation.message()).contains("policy.assigner").contains(assigner);
        assertThat(violation.path()).contains(ODRL_ASSIGNER_ATTRIBUTE);
    }

    @Test
    void shouldLeaveMissingValuesToDefaultValidator() {
        var withoutPolicy = Json.createObjectBuilder().build();
        var withoutAssigner = contractRequest(Json.createArrayBuilder());
        var withoutId = contractRequest(Json.createArrayBuilder().add(Json.createObjectBuilder()));

        assertThat(validator.validate(withoutPolicy).succeeded()).isTrue();
        assertThat(validator.validate(withoutAssigner).succeeded()).isTrue();
        assertThat(validator.validate(withoutId).succeeded()).isTrue();
        assertThat(validator.validate(contractRequest(" ")).succeeded()).isTrue();
    }

    private JsonObject contractRequest(String assigner) {
        return contractRequest(Json.createArrayBuilder().add(Json.createObjectBuilder().add(ID, assigner)));
    }

    private JsonObject contractRequest(JsonArrayBuilder assigner) {
        var policy = Json.createObjectBuilder().add(ODRL_ASSIGNER_ATTRIBUTE, assigner);
        return Json.createObjectBuilder()
                .add(POLICY, Json.createArrayBuilder().add(policy))
                .build();
    }
}
