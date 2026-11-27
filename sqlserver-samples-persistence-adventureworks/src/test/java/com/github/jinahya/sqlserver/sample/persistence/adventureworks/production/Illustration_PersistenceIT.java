package com.github.jinahya.sqlserver.sample.persistence.adventureworks.production;

/*-
 * #%L
 * sqlserver-samples-persistence-adventureworks
 * %%
 * Copyright (C) 2026 Jinahya, Inc.
 * %%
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
 * #L%
 */

import com.github.jinahya.sqlserver.sample.persistence.adventureworks.___Content_TestUtils;
import com.github.jinahya.sqlserver.sample.persistence.adventureworks.___PersistenceIT_Utils;
import com.github.jinahya.sqlserver.sample.persistence.shared._Entity_PersistenceIT;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

class Illustration_PersistenceIT
        extends _Entity_PersistenceIT<Illustration, Integer> {

    Illustration_PersistenceIT() {
        super(Illustration.class, Integer.class, ___PersistenceIT_Utils.PERSISTENCE_UNIT_NAME);
    }

    // ---------------------------------------------------------------------------------------------
    // saves Diagram to target, as stored; the attribute is the text itself
    @Override
    protected void randomEntityInstanceSelected__(final EntityManagerFactory entityManagerFactory,
                                                  final EntityManager entityManager,
                                                  final Illustration entityInstance) {
        super.randomEntityInstanceSelected__(entityManagerFactory, entityManager, entityInstance);
        ___Content_TestUtils.saveXml(entityManager,
                                     Illustration.TABLE_SCHEMA,
                                     Illustration.TABLE_NAME,
                                     Illustration.COLUMN_NAME_DIAGRAM,
                                     Illustration.COLUMN_NAME_ILLUSTRATION_ID,
                                     entityInstance.getIllustrationId(),
                                     Illustration.class,
                                     null,
                                     null);
    }
}
