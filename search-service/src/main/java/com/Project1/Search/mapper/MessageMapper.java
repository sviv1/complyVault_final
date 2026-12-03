package com.Project1.Search.mapper;

import com.Project1.Search.model.Message;

public interface MessageMapper {
    Message mapToMessage(String messageJson) throws Exception;
}
