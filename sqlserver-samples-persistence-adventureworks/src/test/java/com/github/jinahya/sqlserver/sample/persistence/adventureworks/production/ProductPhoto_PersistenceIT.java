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

import java.util.Optional;

class ProductPhoto_PersistenceIT
        extends _Entity_PersistenceIT<ProductPhoto, Integer> {

    ProductPhoto_PersistenceIT() {
        super(ProductPhoto.class, Integer.class, ___PersistenceIT_Utils.PERSISTENCE_UNIT_NAME);
    }

    // ---------------------------------------------------------------------------------------------
    // saves ThumbNailPhoto and LargePhoto to target, each named by its own image format
    @Override
    protected void randomEntityInstanceSelected__(final EntityManagerFactory entityManagerFactory,
                                                  final EntityManager entityManager,
                                                  final ProductPhoto entityInstance) {
        super.randomEntityInstanceSelected__(entityManagerFactory, entityManager, entityInstance);
        Optional.ofNullable(entityInstance.getThumbNailPhoto()).ifPresent(b -> ___Content_TestUtils.save(
                b,
                ___Content_TestUtils.name(ProductPhoto.TABLE_NAME,
                                          entityInstance.getProductPhotoId(),
                                          ProductPhoto.COLUMN_NAME_THUMB_NAIL_PHOTO) +
                "." + ___Content_TestUtils.imageFormatName(b)
        ));
        Optional.ofNullable(entityInstance.getLargePhoto()).ifPresent(b -> ___Content_TestUtils.save(
                b,
                ___Content_TestUtils.name(ProductPhoto.TABLE_NAME,
                                          entityInstance.getProductPhotoId(),
                                          ProductPhoto.COLUMN_NAME_LARGE_PHOTO) +
                "." + ___Content_TestUtils.imageFormatName(b)
        ));
    }
}
