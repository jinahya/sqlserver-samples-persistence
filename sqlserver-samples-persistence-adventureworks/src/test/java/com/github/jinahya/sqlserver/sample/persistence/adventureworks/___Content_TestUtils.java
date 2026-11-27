package com.github.jinahya.sqlserver.sample.persistence.adventureworks;

/*-
 * #%L
 * sqlserver-samples-persistence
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

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Convert;
import jakarta.persistence.EntityManager;
import org.w3c.dom.Document;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import javax.imageio.ImageIO;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Saves the content of an {@code xml} or a {@code varbinary} column of a selected row to a file of
 * {@code target}, as the {@code *_PersistenceIT} classes of the sibling
 * {@code db2-sample-database-persistence} do, so that it can be looked at.
 *
 * <p>An {@code xml} column is saved twice: as the database serializes it, parsed and indented, to
 * {@code <TABLE>_<ID>_<COLUMN>.xml}, and as the attribute converter of the attribute bound to its
 * schema writes it back, parsed and indented, to {@code <TABLE>_<ID>_<COLUMN>_JAXB.xml}.
 */
@SuppressWarnings({
        "java:S101" // Class names should comply with a naming convention
})
public final class ___Content_TestUtils {

    /**
     * Returns the base name, {@code <TABLE>_<ID>_<COLUMN>}, of the files saved for the specified
     * column of the row of the specified id; a character of the id which a file name may not have
     * (the {@code /} of a {@code hierarchyid}) is replaced with {@code _}.
     *
     * @param table  the name of the table.
     * @param id     the identifier of the row.
     * @param column the name of the column.
     * @return the base name of the files.
     */
    public static String name(final String table, final Object id, final String column) {
        final var value = String.valueOf(id).strip().replaceAll("[^A-Za-z0-9._-]", "_");
        return table + "_" + value + "_" + column;
    }

    /**
     * Reads the document stored in the specified {@code xml} column of the row of the specified id,
     * as the database serializes it, not as an attribute converter writes it back.
     *
     * @param entityManager the entity manager to read with.
     * @param table         the schema-qualified name of the table.
     * @param column        the name of the {@code xml} column.
     * @param idColumn      the name of the identifier column.
     * @param id            the identifier of the row.
     * @return the document stored in the column; {@code null} when the column is {@code null}.
     */
    public static String serialized(final EntityManager entityManager, final String table,
                                    final String column, final String idColumn,
                                    final Object id) {
        Objects.requireNonNull(entityManager, "entityManager is null");
        return (String) entityManager.createNativeQuery(
                        "SELECT CAST(" + column + " AS NVARCHAR(MAX))" +
                        " FROM " + table +
                        " WHERE " + idColumn + " = ?1")
                .setParameter(1, id)
                .getSingleResult();
    }

    /**
     * Parses the specified text as an XML document, namespace-aware, refusing a document type
     * declaration.
     *
     * @param text the text to parse.
     * @return the document parsed from the {@code text}.
     */
    public static Document parse(final String text) {
        Objects.requireNonNull(text, "text is null");
        final Document document;
        try {
            final var factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            document = factory.newDocumentBuilder().parse(new InputSource(new StringReader(text)));
        } catch (final ParserConfigurationException | SAXException | IOException e) {
            throw new AssertionError("failed to parse " + text, e);
        }
        assertThat(document.getDocumentElement()).isNotNull();
        return document;
    }

    /**
     * Saves the specified document, indented, in UTF-8, to the specified file of {@code target}.
     *
     * @param document the document to save.
     * @param name     the name of the file.
     * @return the path of the file.
     */
    public static Path save(final Document document, final String name) {
        Objects.requireNonNull(document, "document is null");
        final var path = Path.of("target", Objects.requireNonNull(name, "name is null"));
        try {
            final var factory = TransformerFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            final var transformer = factory.newTransformer();
            transformer.setOutputProperty(OutputKeys.ENCODING, StandardCharsets.UTF_8.name());
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            try (var output = Files.newOutputStream(path)) {
                transformer.transform(new DOMSource(document), new StreamResult(output));
            }
        } catch (final TransformerException | IOException e) {
            throw new AssertionError("failed to save to " + path, e);
        }
        return path;
    }

    /**
     * Writes the specified value of the specified attribute as its attribute converter, the one its
     * {@code @Convert} names, writes it to the column.
     *
     * @param entityClass the class of the entity, or a subclass of the one declaring the attribute.
     * @param attribute   the name of the attribute.
     * @param value       the value of the attribute.
     * @return the text the converter writes for the {@code value}.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static String converted(final Class<?> entityClass, final String attribute,
                                   final Object value) {
        Objects.requireNonNull(entityClass, "entityClass is null");
        Objects.requireNonNull(attribute, "attribute is null");
        for (Class<?> c = entityClass; c != null; c = c.getSuperclass()) {
            final Field field;
            try {
                field = c.getDeclaredField(attribute);
            } catch (final NoSuchFieldException nsfe) {
                continue;
            }
            final var convert = field.getAnnotation(Convert.class);
            assertThat(convert).as("@Convert on %s.%s", c.getName(), attribute).isNotNull();
            try {
                final AttributeConverter converter = (AttributeConverter) convert.converter()
                        .getDeclaredConstructor().newInstance();
                return (String) converter.convertToDatabaseColumn(value);
            } catch (final ReflectiveOperationException roe) {
                throw new AssertionError("failed to instantiate " + convert.converter(), roe);
            }
        }
        throw new AssertionError("no attribute " + attribute + " in " + entityClass);
    }

    /**
     * Saves the document stored in the specified {@code xml} column twice, as described above;
     * does nothing when the column is {@code null}.
     *
     * @param entityManager the entity manager to read with.
     * @param schema        the schema of the table.
     * @param table         the name of the table.
     * @param column        the name of the {@code xml} column.
     * @param idColumn      the name of the identifier column.
     * @param id            the identifier of the row.
     * @param entityClass   the class of the entity.
     * @param attribute     the name of the attribute bound to the document; {@code null} when the
     *                      attribute is the text itself, which has no converter.
     * @param bound         the value of the {@code attribute}.
     */
    public static void saveXml(final EntityManager entityManager, final String schema,
                               final String table, final String column, final String idColumn,
                               final Object id, final Class<?> entityClass,
                               final String attribute, final Object bound) {
        final var serialized = serialized(entityManager, schema + "." + table, column, idColumn,
                                          id);
        if (serialized == null) {
            return;
        }
        final var name = name(table, id, column);
        save(parse(serialized), name + ".xml");
        if (attribute != null && bound != null) {
            save(parse(converted(entityClass, attribute, bound)), name + "_JAXB.xml");
        }
    }

    /**
     * Returns the name of the image format of the specified bytes, by their own content, in lower
     * case ({@code gif}, {@code png}, ...).
     *
     * @param bytes the bytes of the image.
     * @return the name of the image format of the {@code bytes}.
     */
    public static String imageFormatName(final byte[] bytes) {
        Objects.requireNonNull(bytes, "bytes is null");
        try (var input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            final var readers = ImageIO.getImageReaders(input);
            assertThat(readers.hasNext()).as("an image reader for the bytes").isTrue();
            return readers.next().getFormatName().toLowerCase(Locale.ROOT);
        } catch (final IOException ioe) {
            throw new UncheckedIOException("failed to probe the image format", ioe);
        }
    }

    /**
     * Saves the specified bytes to the specified file of {@code target}.
     *
     * @param bytes the bytes to save.
     * @param name  the name of the file.
     * @return the path of the file.
     */
    public static Path save(final byte[] bytes, final String name) {
        Objects.requireNonNull(bytes, "bytes is null");
        final var path = Path.of("target", Objects.requireNonNull(name, "name is null"));
        try {
            Files.write(path, bytes);
        } catch (final IOException ioe) {
            throw new UncheckedIOException("failed to save to " + path, ioe);
        }
        return path;
    }

    // ---------------------------------------------------------------------------------------------
    private ___Content_TestUtils() {
        throw new AssertionError("instantiation is not allowed");
    }
}
