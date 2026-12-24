package cn.firco.uclient.spring;

import cn.firco.uclient.value.eunm.Role;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface UserverWebsiteUserAccessControl {
    String site();

    Role role() default Role.ANONYMOUS;
}
