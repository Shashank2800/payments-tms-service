package com.ina.gtms.model.bulkupdates;

import jakarta.persistence.MappedSuperclass;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@MappedSuperclass
public class BulkCommonResponse implements Serializable {

    @Serial
    private static final long serialVersionUID = 9104423031231169165L;

    private transient Object created;
    private transient Object failed;
}
