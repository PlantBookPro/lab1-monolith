package com.plantarena.feed.application.gateway;

import com.plantarena.feed.domain.FeedCard;
import com.plantarena.feed.domain.FeedCardQuery;
import java.util.List;
import java.util.UUID;


public interface FeedCardRepository {

    void saveAll(List<FeedCard> cards);

    void deleteAllByWindowId(UUID windowId);

    
    List<FeedCard> page(FeedCardQuery query);
}
