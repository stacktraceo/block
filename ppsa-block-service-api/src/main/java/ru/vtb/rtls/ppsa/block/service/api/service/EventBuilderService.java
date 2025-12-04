package ru.vtb.rtls.ppsa.block.service.api.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.vtb.rtls.ppsa.api.generator.exception.EntityNotFoundException;
import ru.vtb.rtls.ppsa.api.generator.util.TimeService;
import ru.vtb.rtls.ppsa.block.service.api.repository.jooq.JooqProductInstanceBlockRepository;
import ru.vtb.rtls.ppsa.dbmodel.collector.CommonEntityCollector;
import ru.vtb.rtls.ppsa.dbmodel.collector.CommonEntityCollectorFactory;
import ru.vtb.rtls.ppsa.dbmodel.mapper.ContextHolder;
import ru.vtb.rtls.ppsa.dbmodel.mapper.ProductInstanceHolder;
import ru.vtb.rtls.ppsa.dbmodel.mapper.builder.BlockProductInstanceWrapper;
import ru.vtb.rtls.ppsa.dbmodel.mapper.builder.LivingWageProductInstanceWrapper;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceBlocksEntity;
import ru.vtb.rtls.ppsa.generated.jooq.tables.pojos.ProductInstanceConditionsEntity;
import ru.vtb.rtls.ppsa.ppsalogicmodel.Event;

import java.util.UUID;

import static ru.vtb.rtls.ppsa.block.service.api.utils.Constants.Systems.PPSA_BLOCK;

@Service
@RequiredArgsConstructor
public class EventBuilderService {

  private final JooqProductInstanceBlockRepository blocksRepository;
  private final CommonEntityCollectorFactory collectorFactory;
  private final TimeService timeService;

  @Transactional(readOnly = true)
  public Event buildBlockEvent(UUID productInstanceId, String blockGuid) {
    ProductInstanceBlocksEntity currentBlock =
        blocksRepository.findMostRecentBlockByBlockGuid(blockGuid);
    if (currentBlock == null) {
      throw new EntityNotFoundException("Block not found by guid: " + blockGuid);
    }

    CommonEntityCollector collector = collectorFactory.createByRestriction(productInstanceId, currentBlock.getId());

    ProductInstanceHolder holder = collector.fulfil();

    ContextHolder ctx = new ContextHolder(PPSA_BLOCK, timeService);
    return new BlockProductInstanceWrapper(holder, ctx).getEvent();
  }

  @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
  public Event buildLwEvent(UUID productInstanceId, ProductInstanceConditionsEntity condition) {
    CommonEntityCollector collector = collectorFactory.createByCondition(productInstanceId, condition);

    ProductInstanceHolder holder = collector.fulfil();

    ContextHolder ctx = new ContextHolder(PPSA_BLOCK, timeService);
    return new LivingWageProductInstanceWrapper(holder, ctx).getEvent();
  }

}
