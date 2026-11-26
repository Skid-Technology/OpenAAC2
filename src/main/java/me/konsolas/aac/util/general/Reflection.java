package me.konsolas.aac.util.general;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.Bukkit;

public final class Reflection {
   private static final String OBC_PREFIX = Bukkit.getServer().getClass().getPackage().getName();
   private static final String NMS_PREFIX = OBC_PREFIX.replace("org.bukkit.craftbukkit", "net.minecraft.server");
   private static final String VERSION = OBC_PREFIX.replace("org.bukkit.craftbukkit", "").replace(".", "");
   private static final Pattern MATCH_VARIABLE = Pattern.compile("\\{([^\\}]+)\\}");

   private Reflection() {
   }

   public static <T> FieldAccessor<T> getField(Class<?> target, String name, Class<T> fieldType) {
      return getField(target, name, fieldType, 0);
   }

   public static <T> FieldAccessor<T> getField(String className, String name, Class<T> fieldType) {
      return getField(getClass(className), name, fieldType, 0);
   }

   public static <T> FieldAccessor<T> getField(Class<?> target, Class<T> fieldType, int index) {
      return getField(target, null, fieldType, index);
   }

   public static <T> FieldAccessor<T> getField(String className, Class<T> fieldType, int index) {
      return getField(getClass(className), fieldType, index);
   }

   private static <T> FieldAccessor<T> getField(Class<?> target, String name, Class<T> fieldType, int index) {
      for (Field field : target.getDeclaredFields()) {
         if ((name == null || field.getName().equals(name)) && fieldType.isAssignableFrom(field.getType()) && index-- <= 0) {
            field.setAccessible(true);
            return new ReflectiveFieldAccessor<>(field);
         }
      }

      if (target.getSuperclass() != null) {
         return getField(target.getSuperclass(), name, fieldType, index);
      } else {
         throw new IllegalArgumentException("Cannot find field with type " + fieldType);
      }
   }

   public static MethodInvoker getMethod(String className, String methodName, Class<?>... params) {
      return getTypedMethod(getClass(className), methodName, null, params);
   }

   public static MethodInvoker getMethod(Class<?> clazz, String methodName, Class<?>... params) {
      return getTypedMethod(clazz, methodName, null, params);
   }

   public static MethodInvoker getTypedMethod(Class<?> clazz, String methodName, Class<?> returnType, Class<?>... params) {
      for (Method method : clazz.getDeclaredMethods()) {
         if ((methodName == null || method.getName().equals(methodName)) && returnType == null
            || method.getReturnType().equals(returnType) && Arrays.equals(method.getParameterTypes(), params)) {
            method.setAccessible(true);
            return new ReflectiveMethodInvoker(method);
         }
      }

      if (clazz.getSuperclass() != null) {
         return getMethod(clazz.getSuperclass(), methodName, params);
      } else {
         throw new IllegalStateException(String.format("Unable to find method %s (%s).", methodName, Arrays.asList(params)));
      }
   }

   public static ConstructorInvoker getConstructor(String className, Class<?>... params) {
      return getConstructor(getClass(className), params);
   }

   public static ConstructorInvoker getConstructor(Class<?> clazz, Class<?>... params) {
      for (Constructor<?> constructor : clazz.getDeclaredConstructors()) {
         if (Arrays.equals(constructor.getParameterTypes(), params)) {
            constructor.setAccessible(true);
            return new ReflectiveConstructorInvoker(constructor);
         }
      }

      throw new IllegalStateException(String.format("Unable to find constructor for %s (%s).", clazz, Arrays.asList(params)));
   }

   @SuppressWarnings("unchecked")
   public static Class<Object> getUntypedClass(String lookupName) {
      return (Class<Object>) getClass(lookupName);
   }

   public static Class<?> getClass(String lookupName) {
      return getCanonicalClass(expandVariables(lookupName));
   }

   public static Class<?> getMinecraftClass(String name) {
      return getCanonicalClass(NMS_PREFIX + "." + name);
   }

   public static Class<?> getCraftBukkitClass(String name) {
      return getCanonicalClass(OBC_PREFIX + "." + name);
   }

   private static Class<?> getCanonicalClass(String canonicalName) {
      try {
         return Class.forName(canonicalName);
      } catch (ClassNotFoundException e) {
         throw new IllegalArgumentException("Cannot find " + canonicalName, e);
      }
   }

   private static String expandVariables(String name) {
      StringBuffer output = new StringBuffer();
      Matcher matcher = MATCH_VARIABLE.matcher(name);

      while (matcher.find()) {
         String variable = matcher.group(1);
         String replacement = "";
         if ("nms".equalsIgnoreCase(variable)) {
            replacement = NMS_PREFIX;
         } else if ("obc".equalsIgnoreCase(variable)) {
            replacement = OBC_PREFIX;
         } else if ("version".equalsIgnoreCase(variable)) {
            replacement = VERSION;
         } else {
            throw new IllegalArgumentException("Unknown variable: " + variable);
         }

         if (replacement.length() > 0 && matcher.end() < name.length() && name.charAt(matcher.end()) != '.') {
            replacement = replacement + ".";
         }

         matcher.appendReplacement(output, Matcher.quoteReplacement(replacement));
      }

      matcher.appendTail(output);
      return output.toString();
   }

   public interface FieldAccessor<T> {
      T get(Object target);

      void set(Object target, Object value);

      boolean hasField(Object target);
   }

   public interface MethodInvoker {
      Object invoke(Object target, Object... arguments);
   }

   public interface ConstructorInvoker {
      Object invoke(Object... arguments);
   }

   private static final class ReflectiveFieldAccessor<T> implements FieldAccessor<T> {
      private final Field field;

      private ReflectiveFieldAccessor(Field field) {
         this.field = field;
      }

      @Override
      @SuppressWarnings("unchecked")
      public T get(Object target) {
         try {
            return (T) this.field.get(target);
         } catch (IllegalAccessException e) {
            throw new RuntimeException("Cannot access reflection.", e);
         }
      }

      @Override
      public void set(Object target, Object value) {
         try {
            this.field.set(target, value);
         } catch (IllegalAccessException e) {
            throw new RuntimeException("Cannot access reflection.", e);
         }
      }

      @Override
      public boolean hasField(Object target) {
         return this.field.getDeclaringClass().isAssignableFrom(target.getClass());
      }
   }

   private static final class ReflectiveMethodInvoker implements MethodInvoker {
      private final Method method;

      private ReflectiveMethodInvoker(Method method) {
         this.method = method;
      }

      @Override
      public Object invoke(Object target, Object... arguments) {
         try {
            return this.method.invoke(target, arguments);
         } catch (Exception e) {
            throw new RuntimeException("Cannot invoke method " + this.method, e);
         }
      }
   }

   private static final class ReflectiveConstructorInvoker implements ConstructorInvoker {
      private final Constructor<?> constructor;

      private ReflectiveConstructorInvoker(Constructor<?> constructor) {
         this.constructor = constructor;
      }

      @Override
      public Object invoke(Object... arguments) {
         try {
            return this.constructor.newInstance(arguments);
         } catch (Exception e) {
            throw new RuntimeException("Cannot invoke constructor " + this.constructor, e);
         }
      }
   }
}
