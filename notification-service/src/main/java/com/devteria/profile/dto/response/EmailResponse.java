package com.devteria.profile.dto.response;

import com.devteria.profile.dto.request.Receipient;
import com.devteria.profile.dto.request.Sender;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class EmailResponse {
   String messageId;
}
