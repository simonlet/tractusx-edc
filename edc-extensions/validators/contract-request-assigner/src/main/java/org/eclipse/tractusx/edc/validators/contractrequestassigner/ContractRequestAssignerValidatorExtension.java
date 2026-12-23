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

import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.runtime.metamodel.annotation.Inject;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.eclipse.edc.validator.jsonobject.JsonObjectValidator;
import org.eclipse.edc.validator.spi.JsonObjectValidatorRegistry;

import static org.eclipse.edc.connector.controlplane.contract.spi.types.negotiation.ContractRequest.CONTRACT_REQUEST_TYPE;
import static org.eclipse.edc.connector.controlplane.contract.spi.types.negotiation.ContractRequest.POLICY;
import static org.eclipse.edc.jsonld.spi.PropertyAndTypeNames.ODRL_ASSIGNER_ATTRIBUTE;

/**
 * Rejects contract requests whose policy assigner is not a DID. A BPN would be mapped to the DID by the BDRS client for
 * the token, but stored unmapped in the negotiation, which then never matches the DID of the provider.
 */
@Extension(ContractRequestAssignerValidatorExtension.NAME)
public class ContractRequestAssignerValidatorExtension implements ServiceExtension {

    public static final String NAME = "Contract Request Assigner Validator Extension";

    @Inject
    private JsonObjectValidatorRegistry validatorRegistry;

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        var validator = JsonObjectValidator.newValidator()
                .verifyObject(POLICY, policy -> policy
                        .verifyObject(ODRL_ASSIGNER_ATTRIBUTE, assigner -> assigner.verifyId(AssignerIsDidValidator::new)))
                .build();
        validatorRegistry.register(CONTRACT_REQUEST_TYPE, validator);
    }
}
