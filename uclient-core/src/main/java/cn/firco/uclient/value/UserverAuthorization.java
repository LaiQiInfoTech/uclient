package cn.firco.uclient.value;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;

@Data
@ToString

@NoArgsConstructor
@AllArgsConstructor
public class UserverAuthorization implements Serializable {
    private UserverUserInfo user;
    private UserverAccessToken userverAccessToken;

}



