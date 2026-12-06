package com.ina.gtms.keyauth.model;

import lombok.*;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Builder
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class UserCreationResult implements Serializable {

    @Serial
    private static final long serialVersionUID = 7620879421306671423L;

    private List<UserDataRequest> successfulUsers;
    private List<UserDataRequest> failedUsers;

}
