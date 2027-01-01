package org.fogofwarlabs.sc4j.scrcrossover;

import org.fogofwarlabs.sc4j.base.exception.Exceptions;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Assertions;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;

/**
 * Runs the classes of one built mod jar in a class loader of their own. The platform and engine packages come only from the test's class loader,
 * every other class and resource from the jar first and then from the test's class loader. The mod's classes share only the engine's types with the
 * test. The test reaches the mod's own public API by reflection: by class name, member name and the arguments, whose count and types select
 * the public method or constructor.
 */
final class ModJarScenario implements AutoCloseable {
    /**
     * The package prefixes of the platform, which only the test's class loader provides.
     */
    private static final @NotNull List<@NotNull String> PLATFORM_PACKAGES = List.of("java.", "javax.", "jdk.", "sun.", "com.sun.",
                                                                                    "org.jetbrains.annotations.");
    /**
     * The package prefix of SC4J: its packages other than the mods' own are the engine's, which only the test's class loader provides.
     */
    private static final @NotNull String SC4J_PACKAGE = "org.fogofwarlabs.sc4j.";
    /**
     * The package prefixes of the classes a mod jar holds: the SC:R mod's and the crossover's own.
     */
    private static final @NotNull List<@NotNull String> MOD_PACKAGES = List.of("org.fogofwarlabs.sc4j.scr.", "org.fogofwarlabs.sc4j.scrcrossover.");

    private static final @NotNull String CLASS_LOADER_NAME_PREFIX = "mod:";

    private static final char PACKAGE_SEPARATOR = '.';
    private static final char RESOURCE_SEPARATOR = '/';

    /**
     * Loads the classes and resources of one mod jar: a class or resource of a shared package ({@link #isShared}) comes only from the parent,
     * any other from the jar first and then from the parent.
     */
    private static final class ModJarClassLoader extends URLClassLoader {
        static {
            registerAsParallelCapable();
        }

        private static boolean isSharedResource(@NotNull String name) {
            return isShared(name.replace(RESOURCE_SEPARATOR, PACKAGE_SEPARATOR));
        }


        private ModJarClassLoader(@NotNull String modId, @NotNull URL jar, @NotNull ClassLoader parent) {
            super(CLASS_LOADER_NAME_PREFIX + modId, new URL[]{jar}, parent);
        }

        /**
         * Loads the class with the specified binary name.
         *
         * @param name    the binary name of the class
         * @param resolve if {@code true} then resolve the class
         * @return the resulting {@code Class} object
         * @throws ClassNotFoundException if the class could not be found
         * @implSpec A class of a shared package is loaded by the parent only; any other class is looked up in the mod jar first and then in
         *         the parent.
         */
        @Override
        protected @NotNull Class<?> loadClass(@NotNull String name, boolean resolve) throws ClassNotFoundException {
            synchronized (this.getClassLoadingLock(name)) {
                Class<?> loaded = this.findLoadedClass(name);

                if (loaded == null) {
                    loaded = isShared(name) ? this.getParent().loadClass(name) : this.loadJarFirst(name);
                }

                if (resolve) {
                    this.resolveClass(loaded);
                }

                return loaded;
            }
        }

        /**
         * Finds the resource with the given name.
         *
         * @param name the resource name
         * @return a {@code URL} object for reading the resource; {@code null} if the resource could not be found
         * @implSpec A resource of a shared package comes from the parent only; any other resource is looked up in the mod jar first and
         *         then in the parent.
         */
        @Override
        public @Nullable URL getResource(@NotNull String name) {
            if (isSharedResource(name)) {
                return this.getParent().getResource(name);
            }

            URL found = this.findResource(name);

            return found != null ? found : this.getParent().getResource(name);
        }

        /**
         * Finds all the resources with the given name.
         *
         * @param name the resource name
         * @return an enumeration of {@link URL} objects for the resource
         * @throws IOException if I/O errors occur
         * @implSpec A resource of a shared package comes from the parent only; otherwise the mod jar's resources come first, followed by
         *         the parent's.
         */
        @Override
        public @NotNull Enumeration<URL> getResources(@NotNull String name) throws IOException {
            if (isSharedResource(name)) {
                return this.getParent().getResources(name);
            }

            List<URL> resources = new ArrayList<>(Collections.list(this.findResources(name)));

            resources.addAll(Collections.list(this.getParent().getResources(name)));

            return Collections.enumeration(resources);
        }

        private @NotNull Class<?> loadJarFirst(@NotNull String name) throws ClassNotFoundException {
            try {
                return this.findClass(name);
            } catch (ClassNotFoundException exception) {
                return this.getParent().loadClass(name);
            }
        }
    }

    /**
     * Checks whether a class belongs to a package that a mod class loader takes only from its parent: the platform's and the engine's.
     *
     * @param className the binary class name
     * @return {@code true} if only the parent may provide the class, {@code false} otherwise
     */
    static boolean isShared(@NotNull String className) {
        if (PLATFORM_PACKAGES.stream().anyMatch(className::startsWith)) {
            return true;
        }

        return className.startsWith(SC4J_PACKAGE) && MOD_PACKAGES.stream().noneMatch(className::startsWith);
    }

    /**
     * Checks that a mod call returned a value.
     *
     * @param value the result
     * @return the result
     */
    static @NotNull Object require(@Nullable Object value) {
        Assertions.assertNotNull(value, "the mod call returns a value");

        return value;
    }

    /**
     * Calls the public method (or, without a name, the public constructor) of a mod class whose parameters take the arguments. A failure of the
     * mod's code comes back as an {@link IllegalStateException} with the mod's exception as its cause. The test fails if no public method or
     * constructor takes the arguments.
     */
    private static @Nullable Object call(@NotNull Class<?> type, @Nullable Object target, @Nullable String name,
                                         @Nullable Object @NotNull ... arguments) throws ReflectiveOperationException {
        Executable[] candidates = name == null ? type.getConstructors() : type.getMethods();

        for (Executable candidate : candidates) {
            if ((name == null || candidate.getName().equals(name)) && accepts(candidate.getParameterTypes(), arguments)) {
                try {
                    return candidate instanceof Constructor<?> constructor ? constructor.newInstance(arguments)
                                                                           : ((Method) candidate).invoke(target, arguments);
                } catch (InvocationTargetException exception) {
                    throw Exceptions.newIllegalStateException(exception.getCause(), "{0}.{1} failed.", type.getName(), name);
                }
            }
        }

        return Assertions.fail(type.getName() + " has no public " + name + " for " + arguments.length + " arguments");
    }

    private static boolean accepts(@NotNull Class<?> @NotNull [] parameters, @Nullable Object @NotNull [] arguments) {
        if (parameters.length != arguments.length) {
            return false;
        }

        for (int index = 0; index < parameters.length; index++) {
            Object argument = arguments[index];
            Class<?> parameter = parameters[index];

            if (argument == null ? parameter.isPrimitive() : !wrap(parameter).isInstance(argument)) {
                return false;
            }
        }

        return true;
    }

    private static @NotNull Class<?> wrap(@NotNull Class<?> type) {
        if (type == int.class) {
            return Integer.class;
        }

        if (type == boolean.class) {
            return Boolean.class;
        }

        return type;
    }


    private final @NotNull ModJarClassLoader loader;

    /**
     * Creates a {@link ModJarScenario} instance with a mod class loader of the jar under the test's class loader.
     *
     * @param modId the mod id, which names the class loader {@code mod:<id>}
     * @param jar   the built mod jar
     * @throws IOException if the jar path is not a valid URL
     */
    ModJarScenario(@NotNull String modId, @NotNull Path jar) throws IOException {
        this.loader = new ModJarClassLoader(modId, jar.toUri().toURL(), ModJarScenario.class.getClassLoader());
    }

    /**
     * Loads and initializes a class of the mod.
     *
     * @param className the binary class name
     * @return the mod's class of the name, initialized
     * @throws ClassNotFoundException if neither the mod nor the runtime has the class
     */
    @NotNull Class<?> loadClass(@NotNull String className) throws ClassNotFoundException {
        return Class.forName(className, true, this.loader);
    }

    /**
     * Calls the public constructor of a mod class that takes the arguments.
     *
     * @param className the binary class name
     * @param arguments the arguments
     * @return the created instance
     * @throws ReflectiveOperationException if the class cannot be loaded or the constructor cannot be called
     */
    @NotNull Object construct(@NotNull String className, @Nullable Object @NotNull ... arguments) throws ReflectiveOperationException {
        return require(call(this.loadClass(className), null, null, arguments));
    }

    /**
     * Calls the public static method of a mod class that takes the arguments.
     *
     * @param className the binary class name
     * @param name      the method name
     * @param arguments the arguments
     * @return the method's result, {@code null} for a {@code void} method
     * @throws ReflectiveOperationException if the class cannot be loaded or the method cannot be called
     */
    @Nullable Object callStatic(@NotNull String className, @NotNull String name, @Nullable Object @NotNull ... arguments) throws ReflectiveOperationException {
        return call(this.loadClass(className), null, name, arguments);
    }

    /**
     * Calls the public method of a mod object that takes the arguments.
     *
     * @param target    the mod object
     * @param name      the method name
     * @param arguments the arguments
     * @return the method's result, {@code null} for a {@code void} method
     * @throws ReflectiveOperationException if the method cannot be called
     */
    @Nullable Object invoke(@NotNull Object target, @NotNull String name, @Nullable Object @NotNull ... arguments) throws ReflectiveOperationException {
        return call(target.getClass(), target, name, arguments);
    }

    /**
     * Closes the mod class loader.
     *
     * @throws IOException if the jar cannot be closed
     */
    @Override
    public void close() throws IOException {
        this.loader.close();
    }
}
