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

import jakarta.json.JsonString;
import org.eclipse.edc.validator.jsonobject.JsonLdPath;
import org.eclipse.edc.validator.spi.ValidationResult;
import org.eclipse.edc.validator.spi.Validator;

import static org.eclipse.edc.validator.spi.Violation.violation;

class AssignerIsDidValidator implements Validator<JsonString> {

    private static final String DID_PREFIX = "did:";

    private final JsonLdPath path;

    AssignerIsDidValidator(JsonLdPath path) {
        this.path = path;
    }

    @Override
    public ValidationResult validate(JsonString id) {
        // a missing or blank id is reported by the default validator of the contract request
        if (id == null || id.getString().isBlank() || id.getString().startsWith(DID_PREFIX)) {
            return ValidationResult.success();
        }

        var message = "policy.assigner must be the DID of the provider, but was '%s'".formatted(id.getString());
        return ValidationResult.failure(violation(message, path.toString()));
    }
}
